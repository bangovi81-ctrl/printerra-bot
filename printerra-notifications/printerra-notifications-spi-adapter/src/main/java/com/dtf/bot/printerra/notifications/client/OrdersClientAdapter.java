package com.dtf.bot.printerra.notifications.client;

import com.dtf.bot.printerra.notifications.enums.StartOrderResult;
import com.dtf.bot.printerra.notifications.spi.OrdersPort;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import java.util.UUID;

public class OrdersClientAdapter implements OrdersPort {
    private final RestClient client;

    public OrdersClientAdapter(RestClient client) {
        this.client = client;
    }

    public record StartOrderRequest(UUID creationEventId, Long executorTelegramId) {}
    public record StartOrderResponse(Integer orderId, String status) {}

    @Override
    public StartOrderResult startOrder(int orderId, UUID creationEventId, Long executorTelegramId) {
        try {
            var answer = client.post().uri("/internal/orders/{orderId}/start", orderId)
                    .contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON)
                    .body(new StartOrderRequest(creationEventId, executorTelegramId))
                    .retrieve().body(StartOrderResponse.class);
            return answer != null && Integer.valueOf(orderId).equals(answer.orderId())
                    && "IN_PROGRESS".equals(answer.status())
                    ? StartOrderResult.STARTED : StartOrderResult.RETRY;
        } catch (RestClientResponseException ex) {
            return switch (ex.getStatusCode().value()) {
                case 403 -> StartOrderResult.DENIED;
                case 404 -> StartOrderResult.NOT_FOUND;
                case 409 -> StartOrderResult.CONFLICT;
                default -> StartOrderResult.RETRY;
            };
        } catch (RestClientException ex) {
            return StartOrderResult.RETRY;
        }
    }
}
