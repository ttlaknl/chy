package main

import (
	"bytes"
	"encoding/json"
	"fmt"
	"io"
	"longcare-gateway/internal/crypto"
	"net/http"
	"net/http/httptest"
	"sort"
	"sync"
	"sync/atomic"
	"testing"
	"time"
)

type capacityResult struct {
	Endpoint    string
	Concurrency int
	TotalReqs   int
	Errors      int64
	DurationSec float64
	RPS         float64
	P50Ms       float64
	P95Ms       float64
}

func runConcurrentLoad(t *testing.T, client *http.Client, method, url string, payload []byte, concurrency, perWorker int) capacityResult {
	t.Helper()
	total := concurrency * perWorker
	latencies := make([]time.Duration, total)
	var errCount atomic.Int64
	var wg sync.WaitGroup
	wg.Add(concurrency)

	start := time.Now()
	for w := 0; w < concurrency; w++ {
		workerID := w
		go func() {
			defer wg.Done()
			for i := 0; i < perWorker; i++ {
				reqStart := time.Now()
				var bodyReader io.Reader
				if payload != nil {
					bodyReader = bytes.NewReader(payload)
				}
				req, err := http.NewRequest(method, url, bodyReader)
				if err != nil {
					errCount.Add(1)
					continue
				}
				if payload != nil {
					req.Header.Set("Content-Type", "application/json")
				}
				resp, err := client.Do(req)
				if err != nil {
					errCount.Add(1)
					continue
				}
				_, _ = io.Copy(io.Discard, resp.Body)
				_ = resp.Body.Close()
				if resp.StatusCode >= 400 {
					errCount.Add(1)
				}
				latencies[workerID*perWorker+i] = time.Since(reqStart)
			}
		}()
	}
	wg.Wait()
	elapsed := time.Since(start)

	sort.Slice(latencies, func(i, j int) bool { return latencies[i] < latencies[j] })
	p50 := float64(latencies[total*50/100].Microseconds()) / 1000.0
	p95Idx := total*95/100 - 1
	if p95Idx < 0 {
		p95Idx = 0
	}
	p95 := float64(latencies[p95Idx].Microseconds()) / 1000.0
	durSec := elapsed.Seconds()

	return capacityResult{
		Endpoint:    fmt.Sprintf("%s %s", method, url),
		Concurrency: concurrency,
		TotalReqs:   total,
		Errors:      errCount.Load(),
		DurationSec: durSec,
		RPS:         float64(total) / durSec,
		P50Ms:       p50,
		P95Ms:       p95,
	}
}

// TestConcurrencyCapacityCurve measures real multi-concurrency RPS & latency percentiles (10 / 50 / 100 workers)
func TestConcurrencyCapacityCurve(t *testing.T) {
	backendStub := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Content-Type", "application/json")
		_, _ = w.Write([]byte(`{"code":"OK","data":{}}`))
	}))
	defer backendStub.Close()

	client := &http.Client{
		Timeout: 10 * time.Second,
		Transport: &http.Transport{
			MaxIdleConns:        256,
			MaxIdleConnsPerHost: 256,
			IdleConnTimeout:     30 * time.Second,
		},
	}

	hbPayload, _ := json.Marshal(map[string]any{
		"workOrderId": "W001", "staffId": "ST001",
		"lat": 30.553, "lng": 114.219,
		"targetLat": 30.5531, "targetLng": 114.2191,
		"radiusMeters": 500,
	})
	h1 := crypto.SM3Hex("GENESIS|1000|{\"step\":1}")
	offPayload, _ := json.Marshal(map[string]any{
		"workOrderId": "W001",
		"packets": []map[string]any{
			{"monotonicClockMs": 1000, "clientEpochMs": 1796112000000, "payload": "{\"step\":1}", "sm3Hash": h1},
		},
	})

	targets := []struct {
		name    string
		method  string
		path    string
		payload []byte
	}{
		{"/edge/time", http.MethodGet, "/edge/time", nil},
		{"/edge/gps/heartbeat", http.MethodPost, "/edge/gps/heartbeat", hbPayload},
		{"/edge/offline/verify", http.MethodPost, "/edge/offline/verify", offPayload},
	}

	concurrencies := []int{10, 50, 100}
	perWorker := 18

	t.Log("ENDPOINT | CONCURRENCY | REQUESTS | ERRORS | RPS | P50_MS | P95_MS")
	for _, tg := range targets {
		for _, c := range concurrencies {
			r, err := buildRouter(backendStub.URL, "http://127.0.0.1:5173")
			if err != nil {
				t.Fatalf("buildRouter failed: %v", err)
			}
			targetSrv := httptest.NewServer(r)
			res := runConcurrentLoad(t, client, tg.method, targetSrv.URL+tg.path, tg.payload, c, perWorker)
			targetSrv.Close()
			t.Logf("%s | c=%d | n=%d | err=%d | rps=%.1f | p50=%.3fms | p95=%.3fms",
				tg.name, res.Concurrency, res.TotalReqs, res.Errors, res.RPS, res.P50Ms, res.P95Ms)
			if res.Errors != 0 {
				t.Fatalf("endpoint %s concurrency %d had %d errors", tg.name, c, res.Errors)
			}
		}
	}
}
