package proxy

import (
	"net/http"
	"net/http/httputil"
	"net/url"
)

func NewAPIProxy(backendURL string) (http.Handler, error) {
	target, err := url.Parse(backendURL)
	if err != nil {
		return nil, err
	}
	rp := httputil.NewSingleHostReverseProxy(target)
	return rp, nil
}
