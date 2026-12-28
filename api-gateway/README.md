# API Gateway

Ponto único de entrada da plataforma. Expõe `/api/v1/**`, remove somente o prefixo `/api` e encaminha a rota `/v1/**` pelo Eureka. Cada rota possui circuit breaker e fallback próprio.

## Execução

```powershell
./mvnw spring-boot:run
Invoke-RestMethod http://localhost:8080/health
```

No Compose, use `EUREKA_URL=http://name-server:8761/eureka`. Os traces do Gateway são exportados via OTLP para o Jaeger configurado em `OTEL_TRACES_ENDPOINT`.

## Validação do fallback

Pare um serviço (por exemplo `docker compose stop agent-service`) e repita a chamada a `/api/v1/agents/chat`. O Gateway responde `503` com o código do serviço indisponível. Reinicie-o com `docker compose start agent-service`.
