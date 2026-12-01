package middleware

import (
	"longcare-gateway/internal/crypto"
	"net/http"
	"sync"
	"time"
)

type RateLimiter struct {
	mu       sync.Mutex
	tokens   float64
	max      float64
	refillPS float64
	last     time.Time
}

func NewRateLimiter(maxTokens, refillPerSec float64) *RateLimiter {
	return &RateLimiter{
		tokens:   maxTokens,
		max:      maxTokens,
		refillPS: refillPerSec,
		last:     time.Now(),
	}
}

func (rl *RateLimiter) Allow() bool {
	rl.mu.Lock()
	defer rl.mu.Unlock()
	now := time.Now()
	elapsed := now.Sub(rl.last).Seconds()
	rl.tokens += elapsed * rl.refillPS
	if rl.tokens > rl.max {
		rl.tokens = rl.max
	}
	rl.last = now
	if rl.tokens < 1 {
		return false
	}
	rl.tokens -= 1
	return true
}

func Wrap(rl *RateLimiter, next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Access-Control-Allow-Origin", "*")
		w.Header().Set("Access-Control-Allow-Methods", "GET, POST, PUT, PATCH, DELETE, OPTIONS")
		w.Header().Set("Access-Control-Allow-Headers", "*")
		w.Header().Set("X-Gateway-Stack", "Go-Edge-Gateway/1.2")
		w.Header().Set("X-Gateway-SM3-Time", crypto.SM3Hex(time.Now().Format(time.RFC3339Nano))[:16])

		if r.Method == http.MethodOptions {
			w.WriteHeader(http.StatusNoContent)
			return
		}
		if rl != nil && !rl.Allow() {
			w.Header().Set("Content-Type", "application/json")
			w.WriteHeader(http.StatusTooManyRequests)
			_, _ = w.Write([]byte(`{"code":"RATE_LIMITED","message":"请求过于频繁，请稍后再试"}`))
			return
		}
		next.ServeHTTP(w, r)
	})
}
