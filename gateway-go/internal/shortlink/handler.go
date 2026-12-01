package shortlink

import (
	"bytes"
	"encoding/json"
	"io"
	"net/http"
	"time"
)

type Handler struct {
	frontendBaseURL string
	backendURL      string
	client          *http.Client
}

func NewHandler(frontendBaseURL, backendURL string) *Handler {
	return &Handler{
		frontendBaseURL: frontendBaseURL,
		backendURL:      backendURL,
		client:          &http.Client{Timeout: 3 * time.Second},
	}
}

func (h *Handler) Redirect(w http.ResponseWriter, r *http.Request) {
	code := r.PathValue("code")
	if code == "" {
		http.Error(w, "missing short code", http.StatusBadRequest)
		return
	}

	visitorKey := r.URL.Query().Get("uid")
	if visitorKey == "" {
		visitorKey = r.RemoteAddr + "|" + r.UserAgent()
	}

	// Non-blocking DB persistence via Java core service
	if h.backendURL != "" {
		go func(sc, vk string) {
			payload, _ := json.Marshal(map[string]string{
				"shortCode":  sc,
				"visitorKey": vk,
				"touchType":  "SHORT_LINK",
			})
			req, err := http.NewRequest(http.MethodPost, h.backendURL+"/api/public/promo/visit", bytes.NewReader(payload))
			if err == nil {
				req.Header.Set("Content-Type", "application/json")
				resp, err := h.client.Do(req)
				if err == nil {
					resp.Body.Close()
				}
			}
		}(code, visitorKey)
	}

	target := h.frontendBaseURL + "/landing/" + code
	http.Redirect(w, r, target, http.StatusFound)
}

// Stats fetches real DB-aggregated funnel stats directly from the Java backend (zero in-memory counters).
func (h *Handler) Stats(w http.ResponseWriter, r *http.Request) {
	if h.backendURL == "" {
		http.Error(w, "BACKEND_URL not configured", http.StatusServiceUnavailable)
		return
	}
	resp, err := h.client.Get(h.backendURL + "/api/promo/funnel")
	if err != nil {
		http.Error(w, err.Error(), http.StatusBadGateway)
		return
	}
	defer resp.Body.Close()
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(resp.StatusCode)
	_, _ = io.Copy(w, resp.Body)
}
