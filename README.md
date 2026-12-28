# Plataforma de Agentes Conversacionais

Plataforma local em microsserviços para conversação com LLM, memória, RAG e ferramentas. O cliente entra pelo API Gateway; o `agent-service` orquestra as integrações internas.

```mermaid
flowchart LR
  C[Cliente] -->|HTTP /api/v1| G[API Gateway]
  G -->|Eureka + HTTP /v1| A[Agent Service]
  A -->|HTTP| L[LLM Gateway]
  A -->|HTTP| M[Memory Service]
  A -->|HTTP| R[Retrieval Service]
  A -->|HTTP| T[Tool Registry]
  A -->|AMQP agent.events| Q[RabbitMQ]
  Q -->|agent.response.generated| M
  M --> P[(PostgreSQL)]
  M --> D[(Redis)]
  R --> V[(ChromaDB)]
  R --> O[Ollama]
  L --> O
  G -. traces OTLP .-> X[Jaeger]
  A -. traces OTLP .-> X
```

## Serviços

| Serviço | Porta | Responsabilidade |
|---|---:|---|
| API Gateway | 8080 | entrada, descoberta, circuit breaker e fallbacks |
| Agent Service | 8081 | orquestração do fluxo |
| LLM Gateway | 8082 | acesso uniforme ao Ollama |
| Memory Service | 8083 | PostgreSQL durável e Redis por 24 h |
| Retrieval Service | 8084 | embeddings e busca no ChromaDB |
| Tool Registry | 8085 | catálogo e calculadora |
| Name Server | 8761 | Eureka |
| RabbitMQ | 5672/15672 | telemetria e gravacao assincrona de contexto |
| Jaeger | 16686/4318 | rastreamento distribuído via OpenTelemetry |

## Subir a plataforma

Requisitos: Docker com Compose e memória suficiente para Ollama, ChromaDB e os serviços Java.

```powershell
docker compose config
docker compose up -d --build
docker compose ps
```

Na primeira execução, Ollama baixa os modelos configurados e pode levar vários minutos. Verifique saúde e descoberta:

```powershell
Invoke-RestMethod http://localhost:8080/health
Invoke-RestMethod http://localhost:8761/health
Invoke-RestMethod http://localhost:8761/eureka/apps -Headers @{Accept='application/json'}
```

## Kubernetes

A proposta tambem pede o caminho de producao em nuvem sobre Kubernetes. Os manifests ficam em `infra/kubernetes` e cobrem namespace, configuracoes, secrets, Deployments, StatefulSets, Services, Ingress, HPA e observabilidade.

```powershell
kubectl apply -k infra/kubernetes
kubectl -n platform-agents get pods
```

Antes de aplicar em um cluster real, publique as imagens dos microsservicos em um registry ou carregue as imagens locais `es2/<servico>:latest` no cluster. O guia completo esta em [infra/kubernetes/README.md](infra/kubernetes/README.md).

## Fluxo ponta a ponta

```powershell
$body = @{
  conversationId = '4fd4e06a-2b50-45b1-9d80-fd4a56ef9911'
  userId = 'af5e26aa-93a9-4f6b-80df-85f3be925f2d'
  message = 'Calcule 2 + 2 e explique o resultado.'
  useMemory = $true
  useRetrieval = $false
} | ConvertTo-Json
Invoke-RestMethod http://localhost:8080/api/v1/agents/chat -Method Post -ContentType application/json -Body $body
```

Com `useMemory=true`, o agente lê e grava o histórico. Com `useRetrieval=true`, a chamada também depende de ChromaDB e do modelo de embeddings. Expressões matemáticas provocam listagem e execução real da ferramenta `calculator`.

## Falhas e observabilidade

### Traces distribuídos no Jaeger

Todos os serviços da aplicação (`api-gateway`, `agent-service`, `memory-service`, `llm-gateway`, `retrieval-service`, `tool-registry` e `name-server`) exportam traces OpenTelemetry por OTLP HTTP para o Jaeger. No ambiente local a amostragem é de 100% para facilitar a demonstração. Abra `http://localhost:16686`, selecione `api-gateway` em **Service** e clique em **Find Traces** após executar um chat.

O trace do chat inclui a entrada HTTP no Gateway, a orquestração do agente, chamadas a memória, retrieval, tools e LLM, a inferência `llm.generate`, publicações no exchange `agent.events` e o consumo da fila `memory.context`. Os endpoints OTLP são `4317` para gRPC e `4318` para HTTP.

- Pare `llm-gateway` para verificar a resposta degradada do agente.
- Pare qualquer serviço roteado para verificar o fallback `503` do Gateway.
- Veja exchange, fila e mensagens em `http://localhost:15672` (credenciais padrão `guest/guest`).
- Consulte os traces distribuídos no Jaeger em `http://localhost:16686` para validar latência, chamadas internas e propagação entre serviços.

Contratos completos: [docs/definicoes-globais.md](docs/definicoes-globais.md). Decisões, experimentos, riscos e evolução: [docs/relatorio-tecnico.md](docs/relatorio-tecnico.md).
