package com.dtf.bot.printerra.orders.client;
import com.dtf.bot.printerra.orders.exception.NotificationPublishException;
import com.dtf.bot.printerra.orders.model.OrderEvent;
import com.dtf.bot.printerra.orders.spi.NotificationsPort;
import org.springframework.http.MediaType;
import org.springframework.web.client.*;
public class NotificationsClientAdapter implements NotificationsPort {
    private final RestClient client;
    public NotificationsClientAdapter(RestClient client){this.client=client;}
    @Override public void publish(OrderEvent event){
        try {
            var response=client.post().uri("/internal/notifications/events")
                    .contentType(MediaType.APPLICATION_JSON).body(event).retrieve().toBodilessEntity();
            if(response.getStatusCode().value()!=202) throw new NotificationPublishException("UNEXPECTED_RESPONSE",false);
        } catch(RestClientResponseException ex){
            int code=ex.getStatusCode().value();
            throw new NotificationPublishException("NOTIFICATIONS_"+code, code==400 || code==409);
        } catch(RestClientException ex){throw new NotificationPublishException("NOTIFICATIONS_TRANSPORT",false);}
    }
}
