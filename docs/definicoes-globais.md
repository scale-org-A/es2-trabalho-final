# Definições Globais do Projeto

## Visão geral

Este projeto implementa uma Plataforma de Agentes Conversacionais com Infraestrutura de Microsserviços.

A aplicação deve executar localmente com Docker Compose, sem depender de recursos de nuvem. A arquitetura utiliza microsserviços independentes, API Gateway, Eureka Service Registry, RabbitMQ, persistência, busca semântica, LLM local e observabilidade básica.

## Fluxo principal da aplicação

```txt
Cliente
  ↓
api-gateway
  ↓
agent-service
  ↓
llm-gateway
memory-service
retrieval-service
tool-registry
RabbitMQ
```

Regra global:

* O cliente chama apenas o `api-gateway`.
* O `api-gateway` roteia chamadas externas para os serviços internos.
* O `agent-service` é o orquestrador principal.
* Serviços internos não devem chamar o `api-gateway`.
* Comunicação interna deve ser feita diretamente pelo nome do serviço no Docker/Eureka.
* Cada microsserviço deve ter seu próprio `/health`, `Dockerfile`, `.env.example` e README próprio.

## Serviços e portas padrão

| Serviço            | Responsável |        Porta |
| ------------------ | ----------- | -----------: |
| api-gateway        | Laura       |         8080 |
| agent-service      | Otavio      |         8081 |
| llm-gateway        | Nicolas     |         8082 |
| memory-service     | Arthur      |         8083 |
| retrieval-service  | Nicolas     |         8084 |
| tool-registry      | Ana         |         8085 |
| name-server        | Ana         |         8761 |
| rabbitmq           | Grupo       | 5672 / 15672 |
| postgres           | Grupo       |         5432 |
| redis              | Grupo       |         6379 |
| ollama             | Grupo       |        11434 |
| chromadb ou qdrant | Grupo       | 8000 ou 6333 |
| jaeger             | Grupo       | 16686 / 4318 |

## Padrões globais de API

Todas as rotas internas dos microsserviços devem usar o prefixo:

```txt
/v1
```

Rotas externas via API Gateway devem usar:

```txt
/api/v1
```

Exemplo:

```txt
POST /api/v1/agents/chat
```

No gateway, essa rota aponta para:

```txt
POST /v1/agents/chat
```

No `agent-service`.

## Headers globais

Todos os serviços devem aceitar os headers:

```http
X-Correlation-Id: uuid
X-User-Id: uuid
```

Uso:

* `X-Correlation-Id`: usado para rastrear a requisição entre serviços.
* `X-User-Id`: usado para identificar o usuário no MVP.

## Resposta padrão de erro

Todos os serviços devem seguir este formato de erro:

```json
{
  "timestamp": "2026-07-03T10:00:00Z",
  "service": "agent-service",
  "code": "SERVICE_UNAVAILABLE",
  "message": "Mensagem descritiva do erro.",
  "correlationId": "uuid",
  "details": {}
}
```

Códigos globais sugeridos:

```txt
VALIDATION_ERROR
SERVICE_UNAVAILABLE
LLM_UNAVAILABLE
MEMORY_UNAVAILABLE
RETRIEVAL_UNAVAILABLE
TOOL_UNAVAILABLE
TIMEOUT
INTERNAL_ERROR
```

## Healthcheck padrão

Todos os serviços devem implementar:

```http
GET /health
```

Resposta esperada:

```json
{
  "service": "nome-do-servico",
  "status": "UP"
}
```

---

# Definições por integrante

## Otavio — agent-service

### Responsabilidade

O `agent-service` recebe as requisições do usuário e orquestra o ciclo agêntico:

```txt
raciocínio → ação → observação → resposta final
```

Ele deve chamar:

* `memory-service` para buscar e salvar histórico.
* `retrieval-service` para buscar contexto via RAG.
* `tool-registry` para listar e executar ferramentas.
* `llm-gateway` para gerar respostas com LLM.
* `RabbitMQ` para publicar eventos assíncronos de telemetria.

### Porta

```txt
8081
```

### Endpoints obrigatórios

```http
GET /health
POST /v1/agents/chat
```

### Contrato: POST /v1/agents/chat

Request:

```json
{
  "conversationId": "4fd4e06a-2b50-45b1-9d80-fd4a56ef9911",
  "userId": "af5e26aa-93a9-4f6b-80df-85f3be925f2d",
  "message": "Calcule 2 + 2 e explique o resultado.",
  "useMemory": true,
  "useRetrieval": true
}
```

Response:

```json
{
  "conversationId": "4fd4e06a-2b50-45b1-9d80-fd4a56ef9911",
  "answer": "2 + 2 = 4.",
  "degraded": false,
  "steps": [
    {
      "type": "MEMORY_READ",
      "service": "memory-service",
      "status": "SUCCESS"
    },
    {
      "type": "RETRIEVAL_SEARCH",
      "service": "retrieval-service",
      "status": "SUCCESS"
    },
    {
      "type": "TOOL_CALL",
      "service": "tool-registry",
      "toolName": "calculator",
      "status": "SUCCESS"
    },
    {
      "type": "LLM_CALL",
      "service": "llm-gateway",
      "status": "SUCCESS"
    }
  ]
}
```

### Fallback obrigatório

Se o `llm-gateway` estiver indisponível, o `agent-service` deve responder:

```json
{
  "conversationId": "uuid",
  "answer": "Não consegui acessar o modelo de linguagem agora. Tente novamente em instantes.",
  "degraded": true,
  "errorCode": "LLM_UNAVAILABLE",
  "steps": [
    {
      "type": "LLM_CALL",
      "service": "llm-gateway",
      "status": "FAILED"
    },
    {
      "type": "FALLBACK",
      "service": "agent-service",
      "status": "SUCCESS"
    }
  ]
}
```

### Variáveis de ambiente

```env
SERVICE_NAME=agent-service
SERVER_PORT=8081

AGENT_USE_MOCKS=true
AGENT_DEFAULT_MODEL=llama3
AGENT_TIMEOUT_MS=5000

LLM_GATEWAY_URL=http://llm-gateway:8082
MEMORY_SERVICE_URL=http://memory-service:8083
RETRIEVAL_SERVICE_URL=http://retrieval-service:8084
TOOL_REGISTRY_URL=http://tool-registry:8085

EUREKA_URL=http://name-server:8761/eureka

RABBITMQ_HOST=rabbitmq
RABBITMQ_PORT=5672
RABBITMQ_USERNAME=guest
RABBITMQ_PASSWORD=guest
```

### Observações de desenvolvimento

O `agent-service` deve ser desenvolvido primeiro com mocks/fakes para não depender dos demais serviços.

Criar interfaces para:

```txt
LlmGatewayClient
MemoryServiceClient
RetrievalServiceClient
ToolRegistryClient
AgentEventPublisher
```

Depois criar implementações fake e HTTP real.

---

## Nicolas — llm-gateway

### Responsabilidade

O `llm-gateway` é o proxy unificado para modelos de linguagem locais. Ele deve esconder detalhes do Ollama/LiteLLM dos outros serviços.

### Porta

```txt
8082
```

### Endpoints obrigatórios

```http
GET /health
POST /v1/llm/generate
```

### Contrato: POST /v1/llm/generate

Request:

```json
{
  "model": "llama3",
  "prompt": "Responda à pergunta do usuário.",
  "temperature": 0.7,
  "maxTokens": 800
}
```

Response:

```json
{
  "model": "llama3",
  "content": "Resposta gerada pelo modelo.",
  "tokensUsed": 312,
  "durationMs": 1840
}
```

### Erro esperado

```json
{
  "timestamp": "2026-07-03T10:00:00Z",
  "service": "llm-gateway",
  "code": "LLM_UNAVAILABLE",
  "message": "O modelo local não está disponível.",
  "correlationId": "uuid",
  "details": {
    "provider": "ollama"
  }
}
```

### Variáveis de ambiente

```env
SERVICE_NAME=llm-gateway
SERVER_PORT=8082
OLLAMA_URL=http://ollama:11434
DEFAULT_MODEL=llama3
EUREKA_URL=http://name-server:8761/eureka
```

---

## Arthur — memory-service

### Responsabilidade

O `memory-service` armazena e recupera histórico de conversação.

Deve usar:

* Redis para memória de curto prazo.
* PostgreSQL para memória de longo prazo.

### Porta

```txt
8083
```

### Endpoints obrigatórios

```http
GET /health
POST /v1/memory/messages
GET /v1/memory/conversations/{conversationId}
```

### Contrato: POST /v1/memory/messages

Request:

```json
{
  "conversationId": "4fd4e06a-2b50-45b1-9d80-fd4a56ef9911",
  "userId": "af5e26aa-93a9-4f6b-80df-85f3be925f2d",
  "role": "USER",
  "content": "Calcule 2 + 2.",
  "timestamp": "2026-07-03T10:00:00Z"
}
```

Response:

```json
{
  "messageId": "27c913b8-f0e2-4f0f-82d6-23f793d3785d",
  "status": "SAVED"
}
```

### Contrato: GET /v1/memory/conversations/{conversationId}

Response:

```json
{
  "conversationId": "4fd4e06a-2b50-45b1-9d80-fd4a56ef9911",
  "messages": [
    {
      "role": "USER",
      "content": "Oi, tudo bem?",
      "timestamp": "2026-07-03T09:58:00Z"
    },
    {
      "role": "ASSISTANT",
      "content": "Tudo certo. Como posso ajudar?",
      "timestamp": "2026-07-03T09:58:04Z"
    }
  ]
}
```

### Variáveis de ambiente

```env
SERVICE_NAME=memory-service
SERVER_PORT=8083

POSTGRES_HOST=postgres
POSTGRES_PORT=5432
POSTGRES_DB=memory_db
POSTGRES_USER=postgres
POSTGRES_PASSWORD=postgres

REDIS_HOST=redis
REDIS_PORT=6379

EUREKA_URL=http://name-server:8761/eureka
```

---

## Nicolas — retrieval-service

### Responsabilidade

O `retrieval-service` fornece busca semântica em documentos para RAG.

Deve usar ChromaDB ou Qdrant.

### Porta

```txt
8084
```

### Endpoints obrigatórios

```http
GET /health
POST /v1/retrieval/documents
POST /v1/retrieval/search
```

### Contrato: POST /v1/retrieval/search

Request:

```json
{
  "query": "O que são microsserviços?",
  "topK": 5
}
```

Response:

```json
{
  "results": [
    {
      "documentId": "72be7085-6501-4f7f-bfa0-f8a598827e7d",
      "content": "Microsserviços são uma abordagem arquitetural...",
      "score": 0.91,
      "metadata": {
        "source": "documento-aula.pdf",
        "page": 2
      }
    }
  ]
}
```

### Contrato: POST /v1/retrieval/documents

Request:

```json
{
  "documentId": "72be7085-6501-4f7f-bfa0-f8a598827e7d",
  "title": "Documento sobre microsserviços",
  "content": "Texto do documento a ser indexado.",
  "metadata": {
    "source": "aula.pdf"
  }
}
```

Response:

```json
{
  "documentId": "72be7085-6501-4f7f-bfa0-f8a598827e7d",
  "status": "INDEXED"
}
```

### Variáveis de ambiente

```env
SERVICE_NAME=retrieval-service
SERVER_PORT=8084
VECTOR_DB_URL=http://chromadb:8000
EUREKA_URL=http://name-server:8761/eureka
```

---

## Ana — tool-registry

### Responsabilidade

O `tool-registry` registra, lista e executa ferramentas que o agente pode invocar.

Para o MVP, deve existir pelo menos a ferramenta:

```txt
calculator
```

### Porta

```txt
8085
```

### Endpoints obrigatórios

```http
GET /health
GET /v1/tools
POST /v1/tools/{toolName}/execute
```

### Contrato: GET /v1/tools

Response:

```json
{
  "tools": [
    {
      "name": "calculator",
      "description": "Executa cálculos matemáticos simples.",
      "inputSchema": {
        "expression": "string"
      }
    }
  ]
}
```

### Contrato: POST /v1/tools/calculator/execute

Request:

```json
{
  "input": {
    "expression": "2 + 2"
  }
}
```

Response:

```json
{
  "toolName": "calculator",
  "result": "4",
  "status": "SUCCESS"
}
```

### Variáveis de ambiente

```env
SERVICE_NAME=tool-registry
SERVER_PORT=8085
EUREKA_URL=http://name-server:8761/eureka
```

---

## Laura — api-gateway

### Responsabilidade

O `api-gateway` é o ponto único de entrada da aplicação.

Ele deve fazer:

* Roteamento.
* Rate limiting, se possível.
* Circuit breaker.
* Fallback.
* Integração com Eureka.

### Porta

```txt
8080
```

### Rotas externas

| Rota externa           | Serviço interno     | Rota interna       |
| ---------------------- | ------------------- | ------------------ |
| `/api/v1/agents/**`    | `agent-service`     | `/v1/agents/**`    |
| `/api/v1/llm/**`       | `llm-gateway`       | `/v1/llm/**`       |
| `/api/v1/memory/**`    | `memory-service`    | `/v1/memory/**`    |
| `/api/v1/retrieval/**` | `retrieval-service` | `/v1/retrieval/**` |
| `/api/v1/tools/**`     | `tool-registry`     | `/v1/tools/**`     |

### Fallbacks mínimos

| Serviço           | Mensagem de fallback                               |
| ----------------- | -------------------------------------------------- |
| agent-service     | O serviço de agentes está indisponível.            |
| llm-gateway       | O modelo de linguagem está indisponível.           |
| memory-service    | Memória indisponível. Continuando sem histórico.   |
| retrieval-service | Busca semântica indisponível. Continuando sem RAG. |
| tool-registry     | Ferramentas indisponíveis.                         |

### Variáveis de ambiente

```env
SERVICE_NAME=api-gateway
SERVER_PORT=8080
EUREKA_URL=http://name-server:8761/eureka
```

---

## Ana — name-server

### Responsabilidade

O `name-server` fornece descoberta de serviços com Eureka Server.

### Porta

```txt
8761
```

### URL local

```txt
http://localhost:8761
```

### URL no Docker Compose

```txt
http://name-server:8761/eureka
```

### Serviços que devem se registrar

```txt
api-gateway
agent-service
llm-gateway
memory-service
retrieval-service
tool-registry
```

### Variáveis de ambiente

```env
SERVICE_NAME=name-server
SERVER_PORT=8761
```

---

# RabbitMQ

## Responsabilidade

O RabbitMQ será usado para comunicação assíncrona.

Fluxo obrigatório para o MVP:

```txt
telemetria do agent-service
```

## Exchange

```txt
agent.events
```

Tipo:

```txt
topic
```

## Routing keys

```txt
agent.request.received
agent.llm.called
agent.tool.called
agent.response.generated
agent.error
```

## Evento padrão

```json
{
  "eventId": "1e495ef2-bd58-4ee4-99e7-fd52d548fb2b",
  "correlationId": "9d8f6e3e-8c3a-4e0a-b73e-0f50fd2f63aa",
  "conversationId": "4fd4e06a-2b50-45b1-9d80-fd4a56ef9911",
  "userId": "af5e26aa-93a9-4f6b-80df-85f3be925f2d",
  "sourceService": "agent-service",
  "type": "LLM_CALLED",
  "timestamp": "2026-07-03T10:00:00Z",
  "metadata": {
    "model": "llama3",
    "durationMs": 1840,
    "status": "SUCCESS"
  }
}
```

Regra:

Se o RabbitMQ estiver indisponível, o fluxo principal do chat não deve quebrar. O serviço deve apenas registrar log de erro e continuar.

---

# Docker Compose

O projeto deve ter um `docker-compose.yaml` na raiz contendo todos os serviços.

Cada microsserviço deve ter:

```txt
Dockerfile
.env.example
README.md
/health
```

Nomes oficiais dos containers/serviços no Compose:

```txt
api-gateway
agent-service
llm-gateway
memory-service
retrieval-service
tool-registry
name-server
rabbitmq
postgres
redis
ollama
chromadb
jaeger
```

---

# Definition of Done global

Um serviço só será considerado pronto quando tiver:

* Endpoint `GET /health`.
* Endpoints obrigatórios implementados.
* Contratos JSON respeitados.
* README próprio.
* `.env.example`.
* Dockerfile.
* Logs básicos.
* Tratamento de erro no padrão global.
* Testes manuais documentados com curl ou Postman.
* Registro no Eureka, quando aplicável.
* Capacidade de rodar isoladamente com mocks ou dependências mínimas.
* Capacidade de rodar integrado via Docker Compose.

---

# Regras de alteração dos contratos

Este arquivo representa a versão inicial dos contratos globais do projeto.

Versão:

```txt
contracts-v0.1
```

Regras:

* Não alterar nome de serviço sem avisar o grupo.
* Não alterar porta sem avisar o grupo.
* Não alterar rota sem avisar o grupo.
* Não renomear campos JSON existentes.
* Não remover campos já definidos.
* Campos novos devem ser opcionais sempre que possível.
* Mudanças incompatíveis devem ser registradas neste arquivo.

---

# Checklist inicial por integrante

## Otavio

* Criar `agent-service`.
* Implementar `/health`.
* Implementar `POST /v1/agents/chat`.
* Criar clients fake para LLM, memória, retrieval e ferramentas.
* Criar clients HTTP reais depois.
* Publicar eventos no RabbitMQ ou usar NoOp enquanto RabbitMQ não estiver pronto.
* Implementar fallback para falha do LLM.

## Nicolas

* Criar `llm-gateway`.
* Integrar com Ollama/LiteLLM.
* Implementar `POST /v1/llm/generate`.
* Criar `retrieval-service`.
* Integrar com ChromaDB ou Qdrant.
* Implementar busca semântica.

## Arthur

* Criar `memory-service`.
* Configurar Redis.
* Configurar PostgreSQL.
* Implementar salvar mensagem.
* Implementar buscar histórico por `conversationId`.

## Ana

* Criar `tool-registry`.
* Implementar ferramenta `calculator`.
* Criar `name-server`.
* Configurar Eureka Server.
* Documentar como os serviços devem se registrar no Eureka.

## Laura

* Criar `api-gateway`.
* Configurar rotas para todos os serviços.
* Configurar circuit breaker.
* Configurar fallbacks.
* Integrar com Eureka.
