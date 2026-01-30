package io.github.luizimcpi;


import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import io.github.luizimcpi.model.Message;
import com.fasterxml.jackson.databind.ObjectMapper;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.apigatewaymanagementapi.ApiGatewayManagementApiClient;
import software.amazon.awssdk.services.apigatewaymanagementapi.model.PostToConnectionRequest;
import software.amazon.awssdk.services.apigatewaymanagementapi.model.PostToConnectionResponse;

import java.net.URI;
import java.util.List;

public class SqsWebSocketHandler implements RequestHandler<SQSEvent, String> {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ApiGatewayManagementApiClient apiGatewayClient;
    private final boolean isLocalDevelopment;

    public SqsWebSocketHandler() {
        // Detecta se está em ambiente de desenvolvimento local
        String localDev = System.getenv("LOCAL_DEVELOPMENT");
        String apiGatewayEndpoint = System.getenv("API_GATEWAY_ENDPOINT");
        
        // Se LOCAL_DEVELOPMENT não estiver definido, detecta automaticamente pelo endpoint
        if (localDev == null) {
            isLocalDevelopment = apiGatewayEndpoint != null && 
                                (apiGatewayEndpoint.contains("localhost") || 
                                 apiGatewayEndpoint.contains("127.0.0.1") ||
                                 apiGatewayEndpoint.contains("localstack"));
        } else {
            isLocalDevelopment = "true".equalsIgnoreCase(localDev);
        }

        // Inicializa o cliente API Gateway apenas se não estiver em desenvolvimento local
        if (!isLocalDevelopment && apiGatewayEndpoint != null) {
            this.apiGatewayClient = ApiGatewayManagementApiClient.builder()
                    .endpointOverride(URI.create(apiGatewayEndpoint))
                    .region(Region.US_EAST_1)
                    .build();
        } else {
            this.apiGatewayClient = null;
            if (isLocalDevelopment) {
                System.out.println("Modo de desenvolvimento local detectado - API Gateway WebSocket não será usado");
            }
        }
    }

    @Override
    public String handleRequest(SQSEvent event, Context context) {
        context.getLogger().log("Processando " + event.getRecords().size() + " mensagens do SQS");

        for (SQSEvent.SQSMessage record : event.getRecords()) {
            try {
                // Parse da mensagem SQS
                String messageBody = record.getBody();
                context.getLogger().log("Mensagem recebida: " + messageBody);

                // Converte para objeto Message
                Message message = objectMapper.readValue(messageBody, Message.class);

                // Envia via WebSocket
                sendWebSocketMessage(message, context);

            } catch (Exception e) {
                context.getLogger().log("Erro ao processar mensagem: " + e.getMessage());
                throw new RuntimeException("Falha ao processar mensagem SQS", e);
            }
        }

        return "Processamento concluído com sucesso";
    }

    private void sendWebSocketMessage(Message message, Context context) {
        try {
            // Converte mensagem para JSON
            String jsonMessage = objectMapper.writeValueAsString(message);

            // Em desenvolvimento local, apenas loga a mensagem
            if (isLocalDevelopment || apiGatewayClient == null) {
                context.getLogger().log("MODO DESENVOLVIMENTO: Mensagem processada (não enviada via WebSocket): " + jsonMessage);
                context.getLogger().log("Em produção, esta mensagem seria enviada para todas as conexões WebSocket ativas");
                return;
            }

            // Em produção, envia via API Gateway WebSocket
            // Lista de connection IDs (em produção, você buscaria do DynamoDB)
            List<String> connectionIds = getActiveConnections();

            if (connectionIds.isEmpty()) {
                context.getLogger().log("Nenhuma conexão WebSocket ativa no momento");
                return;
            }

            for (String connectionId : connectionIds) {
                try {
                    PostToConnectionRequest request = PostToConnectionRequest.builder()
                            .connectionId(connectionId)
                            .data(SdkBytes.fromUtf8String(jsonMessage))
                            .build();

                    PostToConnectionResponse response = apiGatewayClient.postToConnection(request);
                    context.getLogger().log("Mensagem enviada para conexão " + connectionId);

                } catch (Exception e) {
                    context.getLogger().log("Erro ao enviar para conexão " + connectionId + ": " + e.getMessage());
                    // Em produção, remover conexão inválida do DynamoDB
                }
            }

        } catch (Exception e) {
            context.getLogger().log("Erro ao processar mensagem WebSocket: " + e.getMessage());
            // Em desenvolvimento local, não lança exceção para não quebrar o processamento
            if (!isLocalDevelopment) {
                throw new RuntimeException("Falha ao enviar mensagem WebSocket", e);
            }
        }
    }

    private List<String> getActiveConnections() {
        // Em produção, você buscaria as conexões ativas do DynamoDB
        // Para teste, retornamos uma lista mock
        return List.of("test-connection-id-1", "test-connection-id-2");
    }
}

