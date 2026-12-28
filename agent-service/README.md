# Agent Service

No modo real, o historico e lido do `memory-service` por HTTP e o novo contexto e enviado de forma assincrona pelo exchange `agent.events`. A fila `memory.context` e consumida pelo `memory-service`.

Orquestra memória, recuperação semântica, ferramentas e LLM em `POST /v1/agents/chat`.

## Modos

- `AGENT_USE_MOCKS=true`: usa implementações locais para desenvolvimento e testes.
- `AGENT_USE_MOCKS=false`: chama `memory-service`, `retrieval-service`, `tool-registry` e `llm-gateway` por HTTP e publica telemetria no RabbitMQ.

O modo real propaga `X-Correlation-Id` e `X-User-Id`. Falha do LLM produz resposta degradada com `LLM_UNAVAILABLE`; falha ao publicar no RabbitMQ é registrada e não interrompe o chat.

## Execução e validação

```powershell
./mvnw.cmd test
docker compose up -d --build agent-service
Invoke-RestMethod http://localhost:8081/health
```

O agente registra-se no Eureka, exporta traces OpenTelemetry para o Jaeger e publica no exchange tópico `agent.events`. A fila durável `agent.telemetry`, ligada por `agent.#`, permite verificar os eventos no painel RabbitMQ em `http://localhost:15672`.

Para demonstrar o fallback real, execute `docker compose stop llm-gateway`, chame o chat e confirme `degraded=true` e `errorCode=LLM_UNAVAILABLE`; depois execute `docker compose start llm-gateway`.
