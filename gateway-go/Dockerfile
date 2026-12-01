FROM golang:1.25-alpine AS builder
WORKDIR /app
COPY . .
RUN go build -o gateway ./cmd/gateway

FROM alpine:3.20
WORKDIR /app
COPY --from=builder /app/gateway /app/gateway
EXPOSE 8090
ENTRYPOINT ["/app/gateway"]
