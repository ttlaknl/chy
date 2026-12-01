package main

import (
	"bytes"
	"encoding/json"
	"longcare-gateway/internal/crypto"
	"net/http"
	"net/http/httptest"
	"testing"
)

func TestGatewayEdgeRoutes(t *testing.T) {
	router, err := buildRouter("", "http://localhost:5173")
	if err != nil {
		t.Fatalf("buildRouter failed: %v", err)
	}

	// 1. Health check
	rec := httptest.NewRecorder()
	router.ServeHTTP(rec, httptest.NewRequest(http.MethodGet, "/health", nil))
	if rec.Code != http.StatusOK {
		t.Fatalf("/health status = %d", rec.Code)
	}

	// 2. Shortlink 302 redirect
	rec = httptest.NewRecorder()
	router.ServeHTTP(rec, httptest.NewRequest(http.MethodGet, "/s/QINGCHUAN01", nil))
	if rec.Code != http.StatusFound {
		t.Fatalf("/s/QINGCHUAN01 status = %d, want 302", rec.Code)
	}
	if loc := rec.Header().Get("Location"); loc != "http://localhost:5173/landing/QINGCHUAN01" {
		t.Fatalf("unexpected Location: %s", loc)
	}

	// 3. Authoritative server time
	rec = httptest.NewRecorder()
	router.ServeHTTP(rec, httptest.NewRequest(http.MethodGet, "/edge/time", nil))
	if rec.Code != http.StatusOK {
		t.Fatalf("/edge/time status = %d", rec.Code)
	}

	// 4. GPS geofence heartbeat
	hbBody, _ := json.Marshal(map[string]any{
		"workOrderId": "W001", "staffId": "ST001",
		"lat": 30.553, "lng": 114.219,
		"targetLat": 30.5531, "targetLng": 114.2191,
		"radiusMeters": 500,
	})
	rec = httptest.NewRecorder()
	router.ServeHTTP(rec, httptest.NewRequest(http.MethodPost, "/edge/gps/heartbeat", bytes.NewReader(hbBody)))
	if rec.Code != http.StatusOK {
		t.Fatalf("/edge/gps/heartbeat status = %d", rec.Code)
	}

	// 5. Offline SM3 hash chain verify
	h1 := crypto.SM3Hex("GENESIS|1000|{\"step\":1}")
	offBody, _ := json.Marshal(map[string]any{
		"workOrderId": "W001",
		"packets": []map[string]any{
			{"monotonicClockMs": 1000, "clientEpochMs": 1796112000000, "payload": "{\"step\":1}", "sm3Hash": h1},
		},
	})
	rec = httptest.NewRecorder()
	router.ServeHTTP(rec, httptest.NewRequest(http.MethodPost, "/edge/offline/verify", bytes.NewReader(offBody)))
	if rec.Code != http.StatusOK {
		t.Fatalf("/edge/offline/verify status = %d", rec.Code)
	}

	// 6. Pluggable regional adapter
	rec = httptest.NewRecorder()
	router.ServeHTTP(rec, httptest.NewRequest(http.MethodPost, "/edge/adapter/wuhan/qualify", bytes.NewReader([]byte(`{"idNo":"420105194503120028"}`))))
	if rec.Code != http.StatusOK {
		t.Fatalf("/edge/adapter/wuhan/qualify status = %d", rec.Code)
	}
}
