package telemetry

import (
	"encoding/json"
	"longcare-gateway/internal/crypto"
	"math"
	"net/http"
	"time"
)

type Handler struct{}

func NewHandler() *Handler {
	return &Handler{}
}

func (h *Handler) ServerTime(w http.ResponseWriter, r *http.Request) {
	now := time.Now()
	writeJSON(w, http.StatusOK, map[string]any{
		"code": "OK",
		"data": map[string]any{
			"serverEpochMs": now.UnixMilli(),
			"isoTime":       now.Format(time.RFC3339),
			"authority":     "longcare-gateway-go",
		},
	})
}

type heartbeatReq struct {
	WorkOrderID  string  `json:"workOrderId"`
	StaffID      string  `json:"staffId"`
	Lat          float64 `json:"lat"`
	Lng          float64 `json:"lng"`
	TargetLat    float64 `json:"targetLat"`
	TargetLng    float64 `json:"targetLng"`
	RadiusMeters float64 `json:"radiusMeters"`
}

func (h *Handler) GpsHeartbeat(w http.ResponseWriter, r *http.Request) {
	var req heartbeatReq
	if err := json.NewDecoder(r.Body).Decode(&req); err != nil {
		writeJSON(w, http.StatusBadRequest, map[string]any{"code": "INVALID_JSON", "message": err.Error()})
		return
	}
	if req.Lat == 0 || req.Lng == 0 || req.TargetLat == 0 || req.TargetLng == 0 {
		writeJSON(w, http.StatusBadRequest, map[string]any{
			"code":    "INVALID_COORDINATES",
			"message": "必须提供有效的当前定位与客户档案目标经纬度",
		})
		return
	}
	if req.RadiusMeters <= 0 {
		req.RadiusMeters = 500
	}
	distM := haversineMeters(req.Lat, req.Lng, req.TargetLat, req.TargetLng)
	passed := distM <= req.RadiusMeters
	digest := crypto.SM3Hex(req.WorkOrderID + "|" + req.StaffID + "|" + time.Now().Format(time.RFC3339))

	writeJSON(w, http.StatusOK, map[string]any{
		"code": "OK",
		"data": map[string]any{
			"workOrderId":    req.WorkOrderID,
			"distanceMeters": math.Round(distM*10) / 10,
			"radiusMeters":   req.RadiusMeters,
			"geofencePassed": passed,
			"serverEpochMs":  time.Now().UnixMilli(),
			"heartbeatSm3":   digest,
		},
	})
}

type offlineVerifyReq struct {
	WorkOrderID string                 `json:"workOrderId"`
	Packets     []crypto.OfflinePacket `json:"packets"`
}

func (h *Handler) VerifyOfflineChain(w http.ResponseWriter, r *http.Request) {
	var req offlineVerifyReq
	if err := json.NewDecoder(r.Body).Decode(&req); err != nil {
		writeJSON(w, http.StatusBadRequest, map[string]any{"code": "INVALID_JSON", "message": err.Error()})
		return
	}
	ok, reason := crypto.VerifyOfflineHashChain(req.Packets)
	status := http.StatusOK
	code := "OK"
	if !ok {
		status = http.StatusConflict
		code = "OFFLINE_TAMPER_DETECTED"
	}
	writeJSON(w, status, map[string]any{
		"code":    code,
		"message": reason,
		"data": map[string]any{
			"workOrderId": req.WorkOrderID,
			"verified":    ok,
			"packetCount": len(req.Packets),
			"reason":      reason,
		},
	})
}

func haversineMeters(lat1, lng1, lat2, lng2 float64) float64 {
	const R = 6371000.0
	dLat := (lat2 - lat1) * math.Pi / 180.0
	dLng := (lng2 - lng1) * math.Pi / 180.0
	a := math.Sin(dLat/2)*math.Sin(dLat/2) +
		math.Cos(lat1*math.Pi/180.0)*math.Cos(lat2*math.Pi/180.0)*
			math.Sin(dLng/2)*math.Sin(dLng/2)
	return R * 2 * math.Atan2(math.Sqrt(a), math.Sqrt(1-a))
}

func writeJSON(w http.ResponseWriter, status int, payload any) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(status)
	_ = json.NewEncoder(w).Encode(payload)
}
