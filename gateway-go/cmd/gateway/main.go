package main

import (
	"context"
	"encoding/json"
	"log"
	"longcare-gateway/internal/adapter"
	"longcare-gateway/internal/middleware"
	"longcare-gateway/internal/proxy"
	"longcare-gateway/internal/shortlink"
	"longcare-gateway/internal/telemetry"
	"net/http"
	"os"
	"os/signal"
	"syscall"
	"time"
)

func buildRouter(backendURL, frontendBaseURL string) (http.Handler, error) {
	mux := http.NewServeMux()
	sl := shortlink.NewHandler(frontendBaseURL, backendURL)
	tel := telemetry.NewHandler()
	reg := adapter.NewRegistry(backendURL)

	mux.HandleFunc("GET /health", func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Content-Type", "application/json")
		_ = json.NewEncoder(w).Encode(map[string]any{
			"code": "OK",
			"data": map[string]string{
				"status":  "UP",
				"service": "longcare-gateway-go",
				"crypto":  "SM3/SM4",
			},
		})
	})

	// High-concurrency short-link redirect & PV/UV telemetry
	mux.HandleFunc("GET /s/{code}", sl.Redirect)
	mux.HandleFunc("GET /edge/promo/stats", sl.Stats)

	// Authoritative server clock, GPS geofence heartbeat, weak-network offline SM3 chain verification
	mux.HandleFunc("GET /edge/time", tel.ServerTime)
	mux.HandleFunc("POST /edge/gps/heartbeat", tel.GpsHeartbeat)
	mux.HandleFunc("POST /edge/offline/verify", tel.VerifyOfflineChain)

	// Pluggable regional Medicare adapters
	mux.HandleFunc("GET /edge/adapters", reg.ListAdapters)
	mux.HandleFunc("POST /edge/adapter/{city}/qualify", reg.HandleQualify)
	mux.HandleFunc("POST /edge/adapter/{city}/hospital-status", reg.HandleHospitalStatus)

	if backendURL != "" {
		apiProxy, err := proxy.NewAPIProxy(backendURL)
		if err != nil {
			return nil, err
		}
		mux.Handle("/api/", apiProxy)
	}

	rl := middleware.NewRateLimiter(2000, 1000)
	return middleware.Wrap(rl, mux), nil
}

func envOrDefault(k, fallback string) string {
	if v := os.Getenv(k); v != "" {
		return v
	}
	return fallback
}

func main() {
	port := envOrDefault("GATEWAY_PORT", "8090")
	backendURL := envOrDefault("BACKEND_URL", "http://127.0.0.1:8080")
	frontendBase := envOrDefault("FRONTEND_BASE_URL", "http://127.0.0.1:5173")

	handler, err := buildRouter(backendURL, frontendBase)
	if err != nil {
		log.Fatalf("router init failed: %v", err)
	}

	srv := &http.Server{
		Addr:              ":" + port,
		Handler:           handler,
		ReadHeaderTimeout: 5 * time.Second,
	}

	go func() {
		log.Printf("longcare-gateway-go listening on :%s -> backend=%s", port, backendURL)
		if err := srv.ListenAndServe(); err != nil && err != http.ErrServerClosed {
			log.Fatalf("server error: %v", err)
		}
	}()

	stop := make(chan os.Signal, 1)
	signal.Notify(stop, syscall.SIGINT, syscall.SIGTERM)
	<-stop
	ctx, cancel := context.WithTimeout(context.Background(), 5*time.Second)
	defer cancel()
	_ = srv.Shutdown(ctx)
}
