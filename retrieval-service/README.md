# retrieval-service

Microsserviço Spring Boot para indexação e busca semântica de documentos para RAG, na porta `8084`.

## Current scope

- `GET /health` is implemented.
- `POST /v1/retrieval/documents` has its controller and validated DTO contract.
- `POST /v1/retrieval/search` has its controller and validated DTO contract.
- Document indexing generates embeddings with Ollama and persists them in ChromaDB.
- Semantic search returns the closest indexed documents through the documented API contract.
- `RetrievalRepository` keeps the service layer independent from the ChromaDB adapter.

## Dependências

- Ollama com o modelo de embedding `embeddinggemma`.
- ChromaDB para persistência e busca vetorial.
- Eureka para registro e descoberta em execução integrada.

O modelo de embedding é baixado automaticamente quando ainda não existe.

## Execução isolada

O Compose próprio inicia as dependências mínimas (Ollama e ChromaDB). Eureka pode estar fora do ar; o cliente continuará tentando registrar.

```powershell
cd retrieval-service
Copy-Item .env.example .env
docker compose up -d --build
```

Quando o Eureka estiver executando em outro Compose no Windows, use:

```env
EUREKA_URL=http://host.docker.internal:8761/eureka
```

## Execução local sem Docker para a aplicação

```powershell
..\agent-service\mvnw.cmd -f pom.xml spring-boot:run
```

Ollama, ChromaDB e Eureka ainda precisam estar acessíveis pelas URLs configuradas no `.env`.

## Endpoints

- `GET /health`
- `POST /v1/retrieval/documents`
- `POST /v1/retrieval/search`

## Testes manuais com curl

Healthcheck:

```bash
curl http://localhost:8084/health
```

Indexação:

```bash
curl -X POST http://localhost:8084/v1/retrieval/documents \
  -H "Content-Type: application/json" \
  -H "X-Correlation-Id: 9d8f6e3e-8c3a-4e0a-b73e-0f50fd2f63aa" \
  -H "X-User-Id: af5e26aa-93a9-4f6b-80df-85f3be925f2d" \
  -d '{"documentId":"72be7085-6501-4f7f-bfa0-f8a598827e7d","title":"Microsserviços","content":"Microsserviços são serviços pequenos e independentes.","metadata":{"source":"aula.pdf","page":2}}'
```

Busca:

```bash
curl -X POST http://localhost:8084/v1/retrieval/search \
  -H "Content-Type: application/json" \
  -H "X-Correlation-Id: 9d8f6e3e-8c3a-4e0a-b73e-0f50fd2f63aa" \
  -d '{"query":"O que são microsserviços?","topK":5}'
```

Os erros seguem o contrato global com `timestamp`, `service`, `code`, `message`, `correlationId` e `details`.

## Eureka

O nome é fixo como `retrieval-service`; no painel Eureka aparece como `RETRIEVAL-SERVICE`. Para validar o registro junto com o LLM Gateway:

```powershell
..\scripts\validate-eureka.ps1 -ExpectedServices "llm-gateway","retrieval-service"
```

## Testes automatizados

Controller and service tests use mocks at the repository boundary, so CI does not need live Ollama or ChromaDB instances.

```powershell
..\agent-service\mvnw.cmd -f pom.xml test
```
