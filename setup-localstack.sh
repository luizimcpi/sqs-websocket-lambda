#!/bin/bash

echo "Configurando recursos no LocalStack..."

# Aguarda LocalStack estar pronto
sleep 10

# Configurações AWS CLI para LocalStack
export AWS_ACCESS_KEY_ID=test
export AWS_SECRET_ACCESS_KEY=test
export AWS_DEFAULT_REGION=us-east-1
export AWS_ENDPOINT_URL=http://localhost:4566

# Cria fila SQS
echo "Criando fila SQS..."
aws sqs create-queue \
    --queue-name websocket-messages \
    --endpoint-url http://localhost:4566

# Cria tabela DynamoDB para conexões WebSocket
echo "Criando tabela DynamoDB..."
aws dynamodb create-table \
    --table-name WebSocketConnections \
    --attribute-definitions \
        AttributeName=connectionId,AttributeType=S \
    --key-schema \
        AttributeName=connectionId,KeyType=HASH \
    --billing-mode PAY_PER_REQUEST \
    --endpoint-url http://localhost:4566

# Cria API Gateway WebSocket
# NOTA: API Gateway v2 (WebSocket) não está disponível na versão Community do LocalStack
# É necessário usar LocalStack Pro ou implementar WebSocket em produção
# Para desenvolvimento local, focamos apenas no processamento SQS -> Lambda
echo "AVISO: API Gateway WebSocket (apigatewayv2) não está disponível na versão Community do LocalStack"
echo "Para usar WebSocket, você precisa:"
echo "  1. Usar LocalStack Pro, OU"
echo "  2. Implementar WebSocket diretamente em produção"
echo "  3. Para testes locais, o Lambda processará as mensagens SQS normalmente"

# Cria função Lambda
echo "Criando função Lambda..."

# Verifica se o JAR existe
JAR_FILE="./target/sqs-websocket-lambda-1.0.0.jar"
if [ ! -f "$JAR_FILE" ]; then
    echo "ERRO: JAR não encontrado em $JAR_FILE"
    echo "Por favor, execute 'mvn clean package' primeiro para compilar o projeto"
    exit 1
fi

echo "JAR encontrado: $JAR_FILE"

# Obtém o caminho absoluto do JAR
JAR_ABSPATH=$(cd "$(dirname "$JAR_FILE")" && pwd)/$(basename "$JAR_FILE")
echo "Usando caminho absoluto: $JAR_ABSPATH"

# Cria a função Lambda usando o caminho absoluto do host
aws lambda create-function \
    --function-name sqs-websocket-processor \
    --runtime java17 \
    --role arn:aws:iam::000000000000:role/lambda-role \
    --handler io.github.luizimcpi.SqsWebSocketHandler::handleRequest \
    --zip-file "fileb://$JAR_ABSPATH" \
    --timeout 30 \
    --memory-size 512 \
    --environment Variables="{API_GATEWAY_ENDPOINT=http://localhost:4566}" \
    --endpoint-url http://localhost:4566

# Configura trigger SQS para Lambda
QUEUE_ARN=$(aws sqs get-queue-attributes \
    --queue-url http://localhost:4566/000000000000/websocket-messages \
    --attribute-names QueueArn \
    --endpoint-url http://localhost:4566 \
    --query 'Attributes.QueueArn' --output text)

aws lambda create-event-source-mapping \
    --function-name sqs-websocket-processor \
    --event-source-arn $QUEUE_ARN \
    --batch-size 10 \
    --endpoint-url http://localhost:4566

echo "Configuração concluída!"
echo "Para testar, envie uma mensagem para a fila:"
echo "aws sqs send-message --queue-url http://localhost:4566/000000000000/websocket-messages --message-body '{\"id\":\"1\",\"content\":\"Hello WebSocket\",\"timestamp\":$(date +%s),\"type\":\"notification\"}' --endpoint-url http://localhost:4566"
