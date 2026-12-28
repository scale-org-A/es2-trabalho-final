# Name Server

> Servidor de descoberta de serviços da Plataforma de Agentes Conversacionais.

## Informações gerais

- **Nome do serviço:** `name-server`
- **Porta padrão:** `8761`
- **Tecnologia principal:** Spring Boot
- **Service Registry:** Spring Cloud Netflix Eureka Server

## Responsabilidade

O `name-server` fornece descoberta de serviços para os microsserviços da plataforma.

Cada microsserviço registra seu nome, endereço e porta no Eureka. Dessa forma, os demais componentes podem localizar serviços pelo nome lógico, sem depender de endereços fixos.

Exemplo:

```text
Tool Registry inicia
        ↓
registra-se como tool-registry
        ↓
Name Server mantém o registro
        ↓
outros serviços localizam tool-registry pelo nome
```

## Serviços esperados no Eureka

- `api-gateway`
- `agent-service`
- `llm-gateway`
- `memory-service`
- `retrieval-service`
- `tool-registry`

O próprio `name-server` não precisa se registrar em si mesmo.

## Funcionalidades implementadas

- Servidor Eureka ativo.
- Painel web de monitoramento.
- Registro de clientes Eureka.
- Consulta das instâncias registradas.
- Health endpoint.
- Configuração por variáveis de ambiente.
- Execução local com Maven.
- Execução em container Docker.

## Tecnologias utilizadas

- Java 21
- Spring Boot
- Spring Cloud Netflix Eureka Server
- Spring Web
- Maven Wrapper
- Docker

## Estrutura principal

```text
name-server/
├── src/
│   ├── main/
│   │   ├── java/com/es2/nameserver/
│   │   │   ├── HealthController.java
│   │   │   └── NameServerApplication.java
│   │   └── resources/
│   │       └── application.yml
│   └── test/
├── .dockerignore
├── .env.example
├── Dockerfile
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md
```

## Pré-requisitos

Para execução local:

- Java 21
- Git

Para execução em container:

- Docker Desktop

Não é necessário instalar o Maven separadamente, pois o projeto utiliza Maven Wrapper.

## Variáveis de ambiente

Exemplo de `.env.example`:

```env
SERVICE_NAME=name-server
SERVER_PORT=8761
```

## Configuração principal

Arquivo:

```text
src/main/resources/application.yml
```

Configuração esperada:

```yaml
server:
  port: ${SERVER_PORT:8761}

spring:
  application:
    name: ${SERVICE_NAME:name-server}

eureka:
  client:
    register-with-eureka: false
    fetch-registry: false
```

### Significado das propriedades

```yaml
register-with-eureka: false
```

O Name Server não registra a si próprio.

```yaml
fetch-registry: false
```

O Name Server não precisa buscar o catálogo de outro servidor Eureka.

## Como executar localmente

Na pasta `name-server`:

```powershell
.\mvnw.cmd spring-boot:run
```

O terminal deverá indicar que a aplicação iniciou na porta `8761`.

## Acessos

### Painel do Eureka

```text
http://localhost:8761
```

### Endpoint de saúde

```text
http://localhost:8761/health
```

Resposta:

```json
{
  "service": "name-server",
  "status": "UP"
}
```

## Como executar com Docker

### Construir a imagem

Na pasta `name-server`:

```powershell
docker build -t name-server .
```

### Executar o container

```powershell
docker run --rm `
  -p 8761:8761 `
  --env-file .\.env.example `
  name-server
```

Depois acesse:

```text
http://localhost:8761
```

## Configuração de um cliente Eureka

Os microsserviços clientes devem possuir a dependência:

```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
</dependency>
```

Exemplo de configuração local:

```properties
spring.application.name=tool-registry
server.port=8085

eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka
eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
```

Exemplo usando variáveis de ambiente:

```properties
spring.application.name=${SERVICE_NAME:tool-registry}
server.port=${SERVER_PORT:8085}

eureka.client.serviceUrl.defaultZone=${EUREKA_URL:http://localhost:8761/eureka}
eureka.client.register-with-eureka=true
eureka.client.fetch-registry=true
```

## URL do Eureka em cada ambiente

### Execução local

```env
EUREKA_URL=http://localhost:8761/eureka
```

### Docker Compose

```env
EUREKA_URL=http://name-server:8761/eureka
```

Dentro da rede do Docker Compose, os serviços utilizam o nome `name-server` em vez de `localhost`.

## Exemplo no Docker Compose geral

```yaml
services:
  name-server:
    build:
      context: ./name-server
    container_name: name-server
    environment:
      SERVICE_NAME: name-server
      SERVER_PORT: 8761
    ports:
      - "8761:8761"
```

Exemplo de cliente:

```yaml
  tool-registry:
    build:
      context: ./tool-registry
    environment:
      EUREKA_URL: http://name-server:8761/eureka
    depends_on:
      - name-server
```

O `depends_on` organiza a ordem de inicialização, mas não garante que o Eureka já esteja completamente pronto. Os clientes Eureka tentam registrar-se novamente automaticamente.

## Como validar o funcionamento

### 1. Iniciar o Name Server

```powershell
.\mvnw.cmd spring-boot:run
```

### 2. Iniciar um cliente Eureka

Por exemplo, o Tool Registry:

```powershell
cd ..\tool-registry
.\mvnw.cmd spring-boot:run
```

### 3. Abrir o painel

```text
http://localhost:8761
```

Na seção:

```text
Instances currently registered with Eureka
```

deve aparecer:

```text
TOOL-REGISTRY
Status: UP
```

## Endpoint

### Saúde do serviço

```http
GET /health
```

Resposta:

```json
{
  "service": "name-server",
  "status": "UP"
}
```

O painel principal do Eureka é disponibilizado em:

```http
GET /
```

## Comportamento esperado

Quando um microsserviço inicia:

```text
Microsserviço
    ↓
envia registro para /eureka
    ↓
Name Server adiciona a instância ao catálogo
```

Quando o microsserviço permanece ativo:

```text
Microsserviço
    ↓
envia renovações periódicas
    ↓
registro permanece com status UP
```

Quando uma instância deixa de enviar renovações:

```text
Name Server
    ↓
aguarda o período de expiração
    ↓
remove a instância do catálogo
```

A remoção pode não ocorrer imediatamente, pois o Eureka utiliza heartbeats e políticas de proteção.

## Solução de problemas

### O serviço não aparece no Eureka

Verifique no cliente:

```properties
spring.application.name=nome-do-servico
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka
eureka.client.register-with-eureka=true
```

Verifique também se o Name Server foi iniciado antes.

### URL incorreta no Docker

Dentro de um container, isto geralmente está errado:

```env
EUREKA_URL=http://localhost:8761/eureka
```

Use:

```env
EUREKA_URL=http://name-server:8761/eureka
```

### Porta 8761 ocupada

No Windows:

```powershell
netstat -ano | findstr :8761
```

### Painel abre, mas não há instâncias

Isso significa que o servidor está funcionando, mas nenhum cliente se registrou ainda.

### Instância desligada continua aparecendo

A remoção não é instantânea. O Eureka aguarda o vencimento do registro e pode aplicar o modo de autopreservação.

## Segurança

O MVP não implementa autenticação no painel do Eureka.

Em um ambiente de produção, recomenda-se:

- restringir o acesso ao painel;
- usar autenticação;
- limitar exposição de portas;
- utilizar comunicação segura;
- monitorar registros suspeitos.

## Evolução para produção

Em Kubernetes, a descoberta de serviços pode ser feita nativamente por `Services` e DNS interno. Portanto, o Eureka poderia:

- ser mantido temporariamente;
- ser executado de forma redundante;
- ou ser substituído pela descoberta nativa do Kubernetes.

Essa decisão deve considerar compatibilidade, complexidade operacional e necessidade de migração gradual.

## Definition of Done

- [x] Eureka Server configurado
- [x] Porta `8761`
- [x] Painel acessível
- [x] Endpoint `GET /health`
- [x] Variáveis de ambiente
- [x] Dockerfile
- [x] `.env.example`
- [x] Registro do Tool Registry validado
- [ ] Registro de todos os microsserviços
- [ ] Integração no Docker Compose geral
- [ ] Observabilidade integrada ao projeto
