# Memory Service

O `memory-service` consome a fila duravel `memory.context`, ligada a `agent.response.generated`. Cada evento salva a mensagem do usuario e a resposta do assistente no PostgreSQL e no Redis; o `eventId` impede duplicacao em caso de reentrega. A leitura do historico continua disponivel por HTTP.

Armazena o histórico durável no PostgreSQL e mantém uma cópia de curto prazo no Redis por 24 horas.

- `POST /v1/memory/messages`: persiste no PostgreSQL e acrescenta no Redis.
- `GET /v1/memory/conversations/{id}`: consulta o histórico durável.
- `GET /v1/memory/conversations/{id}/short-term`: permite verificar o cache Redis.
- `GET /health`: saúde do serviço.

Execute com `./mvnw spring-boot:run` após configurar as variáveis de `.env.example`, ou use o Compose da raiz. O agente chama os dois endpoints do contrato quando `useMemory=true`.
