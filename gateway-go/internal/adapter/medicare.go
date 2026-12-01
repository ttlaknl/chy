package adapter

import (
	"io"
	"net/http"
	"time"
)

// Registry delegates regional Medicare adapter lookups and queries to DB-backed core service (zero hardcoded mock data).
type Registry struct {
	backendURL string
	client     *http.Client
}

func NewRegistry(backendURL string) *Registry {
	return &Registry{
		backendURL: backendURL,
		client:     &http.Client{Timeout: 5 * time.Second},
	}
}

func (reg *Registry) ListAdapters(w http.ResponseWriter, r *http.Request) {
	reg.forward(w, http.MethodGet, "/api/gateway/adapters", nil)
}

func (reg *Registry) HandleQualify(w http.ResponseWriter, r *http.Request) {
	city := r.PathValue("city")
	reg.forward(w, http.MethodPost, "/api/gateway/adapter/"+city+"/qualify", r.Body)
}

func (reg *Registry) HandleHospitalStatus(w http.ResponseWriter, r *http.Request) {
	city := r.PathValue("city")
	reg.forward(w, http.MethodPost, "/api/gateway/adapter/"+city+"/hospital-status", r.Body)
}

func (reg *Registry) forward(w http.ResponseWriter, method, path string, body io.Reader) {
	if reg.backendURL == "" {
		http.Error(w, "BACKEND_URL not configured", http.StatusServiceUnavailable)
		return
	}
	req, err := http.NewRequest(method, reg.backendURL+path, body)
	if err != nil {
		http.Error(w, err.Error(), http.StatusInternalServerError)
		return
	}
	req.Header.Set("Content-Type", "application/json")
	resp, err := reg.client.Do(req)
	if err != nil {
		http.Error(w, err.Error(), http.StatusBadGateway)
		return
	}
	defer resp.Body.Close()
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(resp.StatusCode)
	_, _ = io.Copy(w, resp.Body)
}
