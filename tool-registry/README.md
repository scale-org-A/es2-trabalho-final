# Tool Registry

> Microsserviço responsável por registrar, listar e executar ferramentas que podem ser invocadas pelos agentes da plataforma.

## Informações gerais

- **Nome do serviço:** `tool-registry`
- **Porta padrão:** `8085`
- **Tecnologia principal:** Spring Boot
- **Persistência:** PostgreSQL
- **Descoberta de serviços:** Eureka Client

## Responsabilidade

O `tool-registry` mantém um catálogo de ferramentas disponíveis para os agentes e oferece uma interface padronizada para consultá-las e executá-las.

Para o MVP, a ferramenta é:

- `calculator`: executa operações matemáticas simples.

O fluxo principal é:

```text
Agent Service
    ↓
consulta ferramentas disponíveis
    ↓
GET /v1/tools
    ↓
seleciona calculator
    ↓
POST /v1/tools/calculator/execute
    ↓
Tool Registry executa a operação
    ↓
retorna o resultado
```

## Funcionalidades implementadas

- Cadastro de ferramentas.
- Persistência das ferramentas no PostgreSQL.
- Listagem das ferramentas habilitadas.
- Busca de ferramenta por UUID.
- Busca de ferramenta por nome.
- Exclusão de ferramenta.
- Execução real da ferramenta `calculator`.
- Cadastro automático da calculadora quando o serviço inicia.
- Validação de entrada.
- Tratamento padronizado de erros.
- Health endpoint.
- Registro automático no Eureka.

## Tecnologias utilizadas

- Java 21
- Spring Boot
- Spring Web
- Spring Data JPA
- PostgreSQL
- Spring Cloud Netflix Eureka Client
- Maven Wrapper
- Docker
- Docker Compose

## Estrutura principal

```text
tool-registry/
├── src/
│   ├── main/
│   │   ├── java/com/es2/tool_registry/
│   │   │   ├── config/
│   │   │   │   └── ToolInitializer.java
│   │   │   ├── controller/
│   │   │   │   ├── HealthController.java
│   │   │   │   └── ToolController.java
│   │   │   ├── dto/
│   │   │   │   ├── ToolExecutionRequest.java
│   │   │   │   ├── ToolExecutionResponse.java
│   │   │   │   ├── ToolSummaryResponse.java
│   │   │   │   └── ToolsResponse.java
│   │   │   ├── exception/
│   │   │   │   ├── ErrorResponse.java
│   │   │   │   ├── GlobalExceptionHandler.java
│   │   │   │   ├── ToolNotFoundException.java
│   │   │   │   └── ToolUnavailableException.java
│   │   │   ├── model/
│   │   │   │   └── Tool.java
│   │   │   ├── repository/
│   │   │   │   └── ToolRepository.java
│   │   │   ├── service/
│   │   │   │   ├── CalculatorService.java
│   │   │   │   └── ToolService.java
│   │   │   └── ToolRegistryApplication.java
│   │   └── resources/
│   │       └── application.properties
│   └── test/
├── .dockerignore
├── .env.example
├── docker-compose.yml
├── Dockerfile
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md
```

## Pré-requisitos

Para execução local:

- Java 21
- Docker Desktop
- Git

Não é necessário instalar o Maven separadamente, pois o projeto utiliza Maven Wrapper.

## Variáveis de ambiente

Exemplo de `.env.example`:

```env
SERVICE_NAME=tool-registry
SERVER_PORT=8085

EUREKA_URL=http://localhost:8761/eureka

DATABASE_URL=jdbc:postgresql://localhost:5433/tool_registry
DATABASE_USERNAME=postgres
DATABASE_PASSWORD=postgres
```

### Valores no Docker Compose geral

Quando o serviço estiver executando dentro da rede do Docker Compose:

```env
EUREKA_URL=http://name-server:8761/eureka
DATABASE_URL=jdbc:postgresql://postgres:5432/tool_registry
```

## Configuração local do PostgreSQL

O `docker-compose.yml` local utiliza:

```yaml
services:
  postgres:
    image: postgres:16
    container_name: tool-registry-postgres
    environment:
      POSTGRES_DB: tool_registry
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: postgres
    ports:
      - "5433:5432"
```

A porta `5433` é usada no computador, enquanto `5432` é a porta interna do container.

## Como executar localmente

### 1. Iniciar o PostgreSQL

Na pasta `tool-registry`:

```powershell
docker compose up -d postgres
```

Verifique:

```powershell
docker compose ps
```

### 2. Iniciar o Name Server

Em outro terminal, na pasta `name-server`:

```powershell
.\mvnw.cmd spring-boot:run
```

O Eureka ficará disponível em:

```text
http://localhost:8761
```

### 3. Iniciar o Tool Registry

Na pasta `tool-registry`:

```powershell
.\mvnw.cmd spring-boot:run
```

O serviço ficará disponível em:

```text
http://localhost:8085
```

### 4. Verificar no Eureka

Acesse:

```text
http://localhost:8761
```

O painel deve exibir:

```text
TOOL-REGISTRY — UP
```

## Como executar com Docker

### Construir a imagem

Na pasta `tool-registry`:

```powershell
docker build -t tool-registry .
```

### Executar o container

O Tool Registry depende do PostgreSQL e do Eureka. Para uma execução isolada, os endereços dessas dependências precisam ser informados corretamente.

Exemplo:

```powershell
docker run --rm `
  -p 8085:8085 `
  -e SERVICE_NAME=tool-registry `
  -e SERVER_PORT=8085 `
  -e EUREKA_URL=http://host.docker.internal:8761/eureka `
  -e DATABASE_URL=jdbc:postgresql://host.docker.internal:5433/tool_registry `
  -e DATABASE_USERNAME=postgres `
  -e DATABASE_PASSWORD=postgres `
  tool-registry
```

Para a entrega final, recomenda-se executar todos os componentes pelo `docker-compose.yaml` geral do projeto.

## Headers globais

O serviço aceita os headers definidos pelo contrato:

```http
X-Correlation-Id: uuid
X-User-Id: uuid
```

O `X-Correlation-Id` é retornado nas respostas de erro quando enviado pelo cliente.

## Endpoints

### Saúde do serviço

```http
GET /health
```

Resposta:

```json
{
  "service": "tool-registry",
  "status": "UP"
}
```

---

### Listar ferramentas disponíveis

```http
GET /v1/tools
```

Resposta:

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

A listagem pública retorna somente ferramentas habilitadas.

---

### Cadastrar uma ferramenta

```http
POST /v1/tools
Content-Type: application/json
```

Exemplo:

```json
{
  "name": "calculator",
  "description": "Executa cálculos matemáticos simples.",
  "endpoint": "internal://calculator",
  "method": "POST",
  "enabled": true
}
```

A ferramenta `calculator` é cadastrada automaticamente ao iniciar o serviço, caso ainda não exista.

---

### Buscar ferramenta por UUID

```http
GET /v1/tools/{id}
```

---

### Buscar ferramenta por nome

```http
GET /v1/tools/name/{name}
```

Exemplo:

```http
GET /v1/tools/name/calculator
```

---

### Excluir ferramenta

```http
DELETE /v1/tools/{id}
```

---

### Executar uma ferramenta

```http
POST /v1/tools/{toolName}/execute
Content-Type: application/json
```

#### Executar a calculadora

```http
POST /v1/tools/calculator/execute
```

Request:

```json
{
  "input": {
    "expression": "15 * 27"
  }
}
```

Response:

```json
{
  "toolName": "calculator",
  "result": "405",
  "status": "SUCCESS"
}
```

## Operações aceitas pela calculadora

A implementação atual aceita uma operação entre dois números:

```text
2 + 2
10 - 3
5 * 4
20 / 5
2.5 * 4
-10 + 3
```

Operadores suportados:

- `+`
- `-`
- `*`
- `/`

Expressões complexas como as seguintes não são aceitas no MVP:

```text
2 + 3 * 4
(2 + 3) * 4
2 ^ 3
```

## Resposta padrão de erro

```json
{
  "timestamp": "2026-07-03T10:00:00Z",
  "service": "tool-registry",
  "code": "VALIDATION_ERROR",
  "message": "Mensagem descritiva do erro.",
  "correlationId": "uuid",
  "details": {}
}
```

### Códigos utilizados

| Código | Situação | HTTP |
|---|---|---:|
| `VALIDATION_ERROR` | Entrada inválida, expressão inválida ou divisão por zero | 400 |
| `TOOL_UNAVAILABLE` | Ferramenta inexistente | 404 |
| `TOOL_UNAVAILABLE` | Ferramenta desativada ou sem executor | 503 |
| `INTERNAL_ERROR` | Erro inesperado | 500 |

## Exemplos de teste

### Listagem no PowerShell

```powershell
Invoke-RestMethod `
  -Uri "http://localhost:8085/v1/tools" `
  -Method Get
```

### Execução da calculadora no PowerShell

```powershell
$body = @{
    input = @{
        expression = "15 * 27"
    }
} | ConvertTo-Json -Depth 3

Invoke-RestMethod `
  -Uri "http://localhost:8085/v1/tools/calculator/execute" `
  -Method Post `
  -ContentType "application/json" `
  -Body $body
```

### Execução com curl

```bash
curl -X POST \
  -H "Content-Type: application/json" \
  -H "X-Correlation-Id: teste-calculadora-001" \
  -d '{
    "input": {
      "expression": "15 * 27"
    }
  }' \
  http://localhost:8085/v1/tools/calculator/execute
```

## Integração com o Agent Service

### URL local

```env
TOOL_REGISTRY_URL=http://localhost:8085
```

### URL no Docker Compose

```env
TOOL_REGISTRY_URL=http://tool-registry:8085
```

O Agent Service deve utilizar:

```http
GET /v1/tools
POST /v1/tools/calculator/execute
```

Fluxo esperado:

```text
Usuário solicita um cálculo
        ↓
Agent Service identifica a necessidade de ferramenta
        ↓
Agent Service consulta ou seleciona calculator
        ↓
Tool Registry executa a expressão
        ↓
Agent Service usa o resultado na resposta final
```

## Integração com o Eureka

Configuração esperada:

```properties
spring.application.name=${SERVICE_NAME:tool-registry}
server.port=${SERVER_PORT:8085}

eureka.client.serviceUrl.defaultZone=${EUREKA_URL:http://localhost:8761/eureka}
eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
```

## Limitações do MVP

- Apenas a ferramenta `calculator` possui executor implementado.
- A calculadora aceita somente uma operação entre dois números.
- Não há autenticação.
- Não há controle de autorização por ferramenta.
- Ferramentas externas podem ser adicionadas futuramente.
- O catálogo usa PostgreSQL, mas a lógica da calculadora é interna ao serviço.

## Melhorias futuras

- Conversor de unidades.
- Executores externos com lista de endpoints permitidos.
- Atualização de ferramentas por `PUT` ou `PATCH`.
- Autenticação e autorização.
- Rastreamento distribuído com OpenTelemetry e Jaeger.
- Testes automatizados de integração.
- Expressões matemáticas complexas.

## Definition of Done

- [x] Endpoint `GET /health`
- [x] Endpoints obrigatórios implementados
- [x] Contratos JSON respeitados
- [x] Persistência em PostgreSQL
- [x] Calculadora funcional
- [x] Erros no padrão global
- [x] Registro no Eureka
- [x] Dockerfile
- [x] `.env.example`
- [x] Testes manuais documentados
- [ ] Integração de ponta a ponta com o Agent Service
- [ ] Execução no Docker Compose geral
- [ ] Observabilidade integrada ao projeto
