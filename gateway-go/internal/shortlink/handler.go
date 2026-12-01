package shortlink

import (
	"bytes"
	"encoding/json"
	"net/http"
	"sync"
	"sync/atomic"
	"time"
)

type Handler struct {
	frontendBaseURL string
	backendURL      string
	client          *http.Client
	mu              sync.RWMutex
	pvCounters      map[string]*atomic.Int64
}

func NewHandler(frontendBaseURL, backendURL string) *Handler {
	return &Handler{
		frontendBaseURL: frontendBaseURL,
		backendURL:      backendURL,
		client:          &http.Client{Timeout: 2 * time.Second},
		pvCounters:      make(map[string]*atomic.Int64),
	}
}

func (h *Handler) Redirect(w http.ResponseWriter, r *http.Request) {
	code := r.PathValue("code")
	if code == "" {
		http.Error(w, "missing short code", http.StatusBadRequest)
		return
	}

	h.mu.Lock()
	cnt, ok := h.pvCounters[code]
	if !ok {
		cnt = &atomic.Int64{}
		h.pvCounters[code] = cnt
	}
	h.mu.Unlock()
	cnt.Add(1)

	visitorKey := r.URL.Query().Get("uid")
	if visitorKey == "" {
		visitorKey = r.RemoteAddr + "|" + r.UserAgent()
	}

	// Async non-blocking visit telemetry to core Java service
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

func (h *Handler) Stats(w http.ResponseWriter, r *http.Request) {
	h.mu.RLock()
	out := make(map[string]int64, len(h.pvCounters))
	for k, v := range h.pvCounters {
		out[k] = v.Load()
	}
	h.mu.RUnlock()

	w.Header().Set("Content-Type", "application/json")
	_ = json.NewEncoder(w).Encode(map[string]any{
		"code": "OK",
		"data": out,
	})
}
