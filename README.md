# SQS-WEBSOCKET-LAMBDA
### Projeto para simular um lambda que é ativado através de uma mensagem que chega via sqs.

## Como usar

## Recursos necessários

```
- aws cli (com region us-east-1 , AWS_SECRET_ACCESS_KEY: test e AWS_ACCESS_KEY_ID: test)
- jdk 17
- maven
```

## Compile o projeto:
```
mvn clean package
```

## Inicie o LocalStack:
```
docker-compose up -d
```

## Configure os recursos necessários através do script
```
chmod +x /scripts/setup-localstack.sh
./scripts/setup-localstack.sh
```

## Teste enviando mensagem para SQS:
```
aws sqs send-message \
    --queue-url http://localhost:4566/000000000000/websocket-messages \
    --message-body '{"id":"1","content":"Hello WebSocket","timestamp":1640995200,"type":"notification"}' \
    --endpoint-url http://localhost:4566
    
```
## Monitore os logs:
```
docker-compose logs -f localstack
```
O projeto está configurado para processar mensagens SQS automaticamente e enviá-las via WebSocket. Em produção, você precisaria implementar o gerenciamento de conexões WebSocket usando DynamoDB para armazenar os connection IDs ativos.