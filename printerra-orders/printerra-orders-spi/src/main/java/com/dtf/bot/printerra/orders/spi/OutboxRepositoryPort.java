package com.dtf.bot.printerra.orders.spi;
import com.dtf.bot.printerra.orders.model.OutboxClaim;
import java.time.Instant;
import java.util.Optional;
public interface OutboxRepositoryPort {
    Optional<OutboxClaim> claimNext(Instant now, Instant leaseUntil);
    void markDelivered(OutboxClaim claim, Instant now);
    void markFailed(OutboxClaim claim, String code, Instant now);
    void reschedule(OutboxClaim claim, String code, Instant next);
}
