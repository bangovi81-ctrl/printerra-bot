package com.dtf.bot.printerra.notifications.client;

import com.dtf.bot.printerra.notifications.enums.StartOrderResult;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class OrdersClientAdapterTest {
    @Test
    void invokesCorrectEndpointAndRejectsNonConfirmedTransition() {
        String token = "t".repeat(32);
        var builder = RestClient.builder().baseUrl("http://orders:8083")
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        var server = MockRestServiceServer.bindTo(builder).build();
        UUID eventId = UUID.randomUUID();
        server.expect(requestTo("http://orders:8083/internal/orders/12345/start"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(content().json("""
                        {"creationEventId":"%s","executorTelegramId":101}
                        """.formatted(eventId)))
                .andRespond(withSuccess("""
                        {"orderId":12345,"status":"IN_PROGRESS"}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://orders:8083/internal/orders/12345/start"))
                .andRespond(withStatus(HttpStatus.CONFLICT));
        var adapter = new OrdersClientAdapter(builder.build());
        assertEquals(StartOrderResult.STARTED, adapter.startOrder(12345, eventId, 101L));
        assertEquals(StartOrderResult.CONFLICT, adapter.startOrder(12345, eventId, 101L));
        server.verify();
    }
}
