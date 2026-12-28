# Kubernetes

Esta pasta implementa a etapa de producao em nuvem pedida na proposta: a mesma plataforma do Docker Compose pode ser executada em um cluster Kubernetes, sem remover o caminho local.

## O que foi modelado

- `Deployment` e `Service` para `api-gateway`, `agent-service`, `llm-gateway`, `memory-service`, `retrieval-service`, `tool-registry` e `name-server`.
- `StatefulSet`, `Service` e PVC para PostgreSQL, Redis, RabbitMQ, Ollama e ChromaDB.
- `ConfigMap` para configuracoes nao sensiveis e script de inicializacao dos bancos.
- `Secret` para credenciais do PostgreSQL e RabbitMQ.
- Observabilidade com OpenTelemetry exportando traces para Jaeger.
- `Ingress` para expor apenas o API Gateway.
- `HorizontalPodAutoscaler` para componentes stateless mais relevantes.

## Imagens esperadas

Os manifests usam imagens locais com o prefixo `es2/`. Em um cluster real, publique as imagens em um registry e substitua esses nomes.

```powershell
docker build -t es2/name-server:latest ./name-server
docker build -t es2/tool-registry:latest ./tool-registry
docker build -t es2/memory-service:latest ./memory-service
docker build -t es2/llm-gateway:latest ./llm-gateway
docker build -t es2/retrieval-service:latest ./retrieval-service
docker build -t es2/agent-service:latest ./agent-service
docker build -t es2/api-gateway:latest ./api-gateway
```

Em Minikube, carregue as imagens no cluster:

```powershell
minikube image load es2/name-server:latest
minikube image load es2/tool-registry:latest
minikube image load es2/memory-service:latest
minikube image load es2/llm-gateway:latest
minikube image load es2/retrieval-service:latest
minikube image load es2/agent-service:latest
minikube image load es2/api-gateway:latest
```

## Aplicar

```powershell
kubectl apply -k infra/kubernetes
kubectl -n platform-agents get pods
kubectl -n platform-agents get svc
```

O primeiro startup pode demorar porque o `llm-gateway` prepara o modelo no Ollama e o `retrieval-service` pode preparar o modelo de embeddings.

## Acesso local

Sem ingress controller, use port-forward:

```powershell
kubectl -n platform-agents port-forward svc/api-gateway 8080:8080
kubectl -n platform-agents port-forward svc/name-server 8761:8761
kubectl -n platform-agents port-forward svc/jaeger 16686:16686
```

Com NGINX Ingress, a entrada esperada e `http://agents.local`. Aponte `agents.local` para o IP do ingress no arquivo de hosts.

## Teste rapido

```powershell
Invoke-RestMethod http://localhost:8080/health

$body = @{
  conversationId = '4fd4e06a-2b50-45b1-9d80-fd4a56ef9911'
  userId = 'af5e26aa-93a9-4f6b-80df-85f3be925f2d'
  message = 'Calcule 2 + 2 e explique o resultado.'
  useMemory = $true
  useRetrieval = $false
} | ConvertTo-Json

Invoke-RestMethod http://localhost:8080/api/v1/agents/chat -Method Post -ContentType application/json -Body $body
```

## Ajustes para nuvem real

- Trocar os bancos, RabbitMQ, Redis e possivelmente ChromaDB por servicos gerenciados, mantendo os Services internos como nomes estaveis ou ajustando o `ConfigMap`.
- Publicar imagens versionadas em registry privado e trocar `:latest` por tags imutaveis ou digest.
- Substituir os valores do `Secret` por um provedor de segredos, como External Secrets, Vault ou Secret Manager da nuvem.
- Configurar TLS no Ingress e autenticar chamadas externas no API Gateway.
- Usar StorageClass apropriada, backup e politica de retencao para PVCs.
- Rodar Ollama em node pool separado, com afinidade, limites de memoria e GPU quando disponivel.
- Ativar `metrics-server` para HPA e manter traces OTLP no Jaeger para diagnostico de latencia entre servicos.
- Adicionar NetworkPolicies para permitir apenas o trafego necessario entre gateway, servicos e infraestrutura.
