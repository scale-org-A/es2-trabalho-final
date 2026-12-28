# Relatório técnico

## Metodologia e decisões

O sistema foi dividido por capacidade e cada serviço mantém seu contrato `/v1`. O Gateway é a única entrada externa e usa Eureka para resolver instâncias. O agente depende de interfaces; beans condicionais selecionam fakes no desenvolvimento ou clientes HTTP no Compose. Essa decisão mantém testes rápidos sem fingir integração em produção.

PostgreSQL é a fonte durável da memória. Redis mantém uma visão curta com TTL de 24 horas, consultável pelo endpoint `short-term`. ChromaDB armazena vetores produzidos pelo Ollama. RabbitMQ desacopla telemetria por um exchange tópico; a publicação é best effort porque observabilidade não deve bloquear a resposta ao usuário.

## Experimentos reproduzíveis

1. Execute `docker compose up -d --build` e confirme seis aplicações em `/eureka/apps`.
2. Indexe um documento em `/api/v1/retrieval/documents` e pesquise em `/api/v1/retrieval/search`.
3. Envie uma expressão matemática a `/api/v1/agents/chat` e confira os steps `TOOL_CALL` e `LLM_CALL`.
4. Consulte a conversa no `memory-service` e a fila `agent.telemetry` no RabbitMQ.
5. Pare `llm-gateway`; uma nova conversa deve retornar `degraded=true`, `LLM_UNAVAILABLE`, `LLM_CALL=FAILED` e `FALLBACK=SUCCESS`.
6. Consulte o trace do `agent-service` no Jaeger após as chamadas e valide a propagação do fluxo pelo Gateway, agente, LLM, memória, retrieval e ferramentas.

Os testes automatizados de cada módulo são executados com `./mvnw.cmd test`; o LLM Gateway usa `pytest` conforme seu README.

## Trade-offs e dificuldades

Ollama torna o ambiente privado e reproduzível, mas aumenta tempo de inicialização e consumo de memória. Descoberta via Eureka é didática e permite múltiplas instâncias, embora os nomes DNS do Compose já resolvessem o ambiente local. A telemetria assíncrona pode perder eventos durante indisponibilidade do broker; o benefício é preservar o fluxo principal. O cache Redis atual acelera acesso à memória curta e expira sozinho, enquanto a leitura contratual continua consistente pelo PostgreSQL.

## Segurança, desempenho e disponibilidade

O MVP não implementa autenticação; `X-User-Id` identifica o usuário, mas não prova identidade. Uma evolução deve adicionar OAuth2/OIDC no Gateway, TLS, rotação de segredos e autorização por usuário nas consultas de memória. Limites de payload, rate limiting e isolamento de ferramentas reduzem abuso.

Os principais custos são inferência e embeddings. Cache de respostas, batching de embeddings, limites de concorrência e modelos menores reduzem latência. Serviços stateless podem ganhar réplicas; PostgreSQL, Redis, RabbitMQ e ChromaDB precisam de backup, replicação e políticas de recuperação. Timeouts, circuit breakers do Gateway e fallback do agente limitam falhas em cascata.

## Evolução para nuvem e Kubernetes

Em Kubernetes, cada aplicação vira `Deployment` e `Service`; bancos e broker devem preferencialmente usar serviços gerenciados ou `StatefulSet` com volumes. `ConfigMap` recebe configuração não sensível e `Secret` recebe credenciais. Probes usam `/health` ou Actuator. HPA pode escalar Gateway, agente e serviços stateless por CPU e latência. Ingress substitui a publicação direta do Gateway; NetworkPolicies restringem tráfego interno. Eureka pode ser mantido para compatibilidade, mas o DNS nativo do Kubernetes permite removê-lo após migrar os clientes.

Os artefatos Kubernetes foram materializados em `infra/kubernetes`: `Deployment`/`Service` para os microsserviços, `StatefulSet`/PVC para componentes com estado, `ConfigMap`/`Secret` para configuração, `Ingress` para entrada pelo Gateway, HPA para escala horizontal e manifest de Jaeger para receber traces OpenTelemetry.

Jaeger recebe spans via OTLP HTTP em `4318` e expõe a interface em `16686`. Ollama requer nó com recursos adequados, possivelmente GPU, afinidade e volume para modelos. Estratégias rolling/canary, PodDisruptionBudget, backups e testes de restauração completam a disponibilidade.

## Conclusão

A arquitetura prioriza contratos observáveis e degradação controlada. O caminho crítico agora possui integração HTTP real, telemetria AMQP, descoberta e traces distribuídos via OpenTelemetry/Jaeger. Os riscos restantes concentram-se no custo operacional do modelo local, ausência de identidade forte e durabilidade dos componentes de infraestrutura.
