package com.dtf.bot.printerra.orders.scheduler;
import com.dtf.bot.printerra.orders.api.OutboxDeliveryApi;
import org.springframework.scheduling.annotation.Scheduled;
public class OutboxWorker {
    private final OutboxDeliveryApi delivery;
    public OutboxWorker(OutboxDeliveryApi delivery){this.delivery=delivery;}
    @Scheduled(fixedDelayString="${app.orders.outbox-delay-ms:1000}")
    public void tick(){
        try{delivery.deliverNext();}
        catch(RuntimeException ex){System.getLogger(getClass().getName()).log(System.Logger.Level.WARNING,
                "Outbox delivery failed; lease recovery will retry");}
    }
}
