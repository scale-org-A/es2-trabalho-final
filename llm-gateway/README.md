# LLM Gateway

No Compose, o modelo padrao e preparado e aquecido durante o startup. `OLLAMA_KEEP_ALIVE=-1` o mantem carregado para evitar timeout na primeira conversa depois de um periodo ocioso; o `agent-service` somente inicia quando o healthcheck do gateway fica saudavel.

Microsserviço FastAPI que fornece uma API única para modelos de linguagem por meio do LiteLLM.

## Arquitetura

```text
llm-gateway/
├── src/
│   ├── main.py                  # composição e lifecycle da aplicação
│   ├── routes/                  # endpoints e dependências FastAPI
│   ├── services/                # regras e casos de uso
│   ├── models/                  # contratos Pydantic
│   ├── providers/               # interface LLM e adaptador LiteLLM
│   ├── infrastructure/          # Eureka e provisionamento de modelos
│   └── core/                    # configuração, erros e middleware
├── tests/
├── .env.example
├── Dockerfile
├── docker-compose.yml
├── pyproject.toml
└── requirements*.txt
```

O fluxo de inferência é `route -> service -> LiteLlmProvider -> LiteLLM -> upstream`. As rotas e os serviços não conhecem o SDK ou o protocolo de Ollama, OpenAI, Anthropic ou outro provedor.

O provedor é selecionado por `LITELLM_PROVIDER`. O modelo público `llama3`, por exemplo, é enviado ao LiteLLM como `ollama/llama3`. Para trocar o upstream, altere a configuração; o contrato HTTP e a camada de serviço permanecem iguais.

## Inicialização segura do modelo

Antes de aceitar tráfego, o gateway:

1. consulta `GET /api/tags` no Ollama;
2. verifica se `DEFAULT_MODEL` já existe;
3. se necessário e autorizado, executa `POST /api/pull` com `stream=false`;
4. só conclui o startup depois que o modelo estiver disponível.

O pull possui timeout próprio e lock assíncrono para impedir downloads duplicados. Essa integração direta é apenas de provisionamento; nenhuma geração chama `/api/generate` diretamente. Toda inferência passa por `litellm.acompletion`.

Modelos recebidos pela API precisam estar em `LLM_ALLOWED_MODELS`, evitando uso arbitrário de modelos. O limite `LLM_MAX_CONCURRENT_REQUESTS` protege o upstream contra excesso de gerações simultâneas.

O registro no Eureka é sempre ativado e o nome `llm-gateway` é uma constante da aplicação.

## Variáveis de ambiente

```env
SERVER_HOST=0.0.0.0
SERVER_PORT=8082

LITELLM_PROVIDER=ollama
LITELLM_API_BASE=http://ollama:11434
LITELLM_REQUEST_TIMEOUT_SECONDS=60
DEFAULT_MODEL=llama3
LLM_ALLOWED_MODELS=llama3
LLM_MAX_CONCURRENT_REQUESTS=4
OLLAMA_AUTO_PULL_MODEL=true
OLLAMA_PULL_TIMEOUT_SECONDS=900

EUREKA_URL=http://name-server:8761/eureka
EUREKA_INSTANCE_HOST=llm-gateway
EUREKA_HEARTBEAT_INTERVAL_SECONDS=30
```

Em produção, fixe `ollama/ollama` por versão ou digest aprovado no Compose em vez de depender permanentemente de `latest`.

## Execução local

```powershell
cd llm-gateway
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements-dev.txt
Copy-Item .env.example .env
uvicorn src.main:app --host 0.0.0.0 --port 8082 --reload
```

Para execução fora do Docker, altere `LITELLM_API_BASE` e `EUREKA_URL` para `localhost`. No Compose isolado, use `http://host.docker.internal:8761/eureka`; no Compose integrado, a URL é `http://name-server:8761/eureka`.

## Docker

```powershell
docker compose up --build
```

Não é necessário executar `ollama pull` manualmente: o código prepara `DEFAULT_MODEL` durante o startup.

## Endpoints

```http
GET /health
```

```http
POST /v1/llm/generate
X-Correlation-Id: 9d8f6e3e-8c3a-4e0a-b73e-0f50fd2f63aa
X-User-Id: af5e26aa-93a9-4f6b-80df-85f3be925f2d
Content-Type: application/json

{
  "model": "llama3",
  "prompt": "Responda à pergunta do usuário.",
  "temperature": 0.7,
  "maxTokens": 800
}
```

## Testes manuais com curl

Healthcheck:

```bash
curl http://localhost:8082/health
```

Geração:

```bash
curl -X POST http://localhost:8082/v1/llm/generate \
  -H "Content-Type: application/json" \
  -H "X-Correlation-Id: 9d8f6e3e-8c3a-4e0a-b73e-0f50fd2f63aa" \
  -H "X-User-Id: af5e26aa-93a9-4f6b-80df-85f3be925f2d" \
  -d '{"model":"llama3","prompt":"Responda à pergunta do usuário.","temperature":0.7,"maxTokens":800}'
```

Os erros seguem o contrato global com `timestamp`, `service`, `code`, `message`, `correlationId` e `details`.

## Validação no Eureka

No painel Eureka o serviço aparece como `LLM-GATEWAY`. Com o Name Server e o Retrieval Service iniciados:

```powershell
..\scripts\validate-eureka.ps1 -ExpectedServices "llm-gateway","retrieval-service"
```

## Testes

```powershell
pytest
```

Os testes substituem LiteLLM, o provisionador e Eureka por implementações injetadas; o lifecycle de produção continua sempre usando Eureka.
