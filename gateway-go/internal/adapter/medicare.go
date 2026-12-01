package adapter

import (
	"encoding/json"
	"net/http"
	"time"
)

// RegionalMedicareAdapter isolates protocol differences across national coordination regions (BR-10 / RISK-02).
type RegionalMedicareAdapter interface {
	CityCode() string
	CityName() string
	Protocol() string
	CheckEligibility(idNo string) map[string]any
	QueryHospitalStatus(idNo string) map[string]any
}

type MockRegionalAdapter struct {
	code     string
	name     string
	protocol string
}

func (m *MockRegionalAdapter) CityCode() string { return m.code }
func (m *MockRegionalAdapter) CityName() string { return m.name }
func (m *MockRegionalAdapter) Protocol() string { return m.protocol }

func (m *MockRegionalAdapter) CheckEligibility(idNo string) map[string]any {
	return map[string]any{
		"cityCode":        m.code,
		"cityName":        m.name,
		"protocol":        m.protocol,
		"eligible":        true,
		"insuranceType":   "职工/城乡长护险",
		"disabilityLevel": "中度失能",
		"checkedAt":       time.Now().Format(time.RFC3339),
		"mocked":          true,
	}
}

func (m *MockRegionalAdapter) QueryHospitalStatus(idNo string) map[string]any {
	inHospital := len(idNo) > 0 && idNo[len(idNo)-1] == '5'
	return map[string]any{
		"cityCode":      m.code,
		"cityName":      m.name,
		"inHospital":    inHospital,
		"meltFuseAlert": inHospital,
		"checkedAt":     time.Now().Format(time.RFC3339),
		"mocked":        true,
	}
}

type Registry struct {
	adapters map[string]RegionalMedicareAdapter
}

func NewRegistry() *Registry {
	return &Registry{
		adapters: map[string]RegionalMedicareAdapter{
			"wuhan":     &MockRegionalAdapter{code: "420100", name: "武汉市（样板统筹区）", protocol: "RESTful + 国密SM4前置机"},
			"qianjiang": &MockRegionalAdapter{code: "429005", name: "潜江市（地市准入参照）", protocol: "WebService SOAP 适配"},
		},
	}
}

func (reg *Registry) ListAdapters(w http.ResponseWriter, r *http.Request) {
	list := make([]map[string]string, 0, len(reg.adapters))
	for key, a := range reg.adapters {
		list = append(list, map[string]string{
			"key":      key,
			"cityCode": a.CityCode(),
			"cityName": a.CityName(),
			"protocol": a.Protocol(),
		})
	}
	w.Header().Set("Content-Type", "application/json")
	_ = json.NewEncoder(w).Encode(map[string]any{"code": "OK", "data": list})
}

func (reg *Registry) HandleQualify(w http.ResponseWriter, r *http.Request) {
	city := r.PathValue("city")
	a, ok := reg.adapters[city]
	if !ok {
		http.Error(w, "unknown regional adapter", http.StatusNotFound)
		return
	}
	var body struct {
		IdNo string `json:"idNo"`
	}
	_ = json.NewDecoder(r.Body).Decode(&body)
	w.Header().Set("Content-Type", "application/json")
	_ = json.NewEncoder(w).Encode(map[string]any{"code": "OK", "data": a.CheckEligibility(body.IdNo)})
}

func (reg *Registry) HandleHospitalStatus(w http.ResponseWriter, r *http.Request) {
	city := r.PathValue("city")
	a, ok := reg.adapters[city]
	if !ok {
		http.Error(w, "unknown regional adapter", http.StatusNotFound)
		return
	}
	var body struct {
		IdNo string `json:"idNo"`
	}
	_ = json.NewDecoder(r.Body).Decode(&body)
	w.Header().Set("Content-Type", "application/json")
	_ = json.NewEncoder(w).Encode(map[string]any{"code": "OK", "data": a.QueryHospitalStatus(body.IdNo)})
}
