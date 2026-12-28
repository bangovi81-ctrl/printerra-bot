package com.dtf.bot.printerra.orders.repository;

import com.dtf.bot.printerra.orders.enums.EventType;
import com.dtf.bot.printerra.orders.model.*;
import com.dtf.bot.printerra.orders.spi.OutboxRepositoryPort;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import java.time.*;
import java.util.*;
public class JdbcOutboxRepositoryAdapter implements OutboxRepositoryPort {
    private final NamedParameterJdbcTemplate jdbc;
    public JdbcOutboxRepositoryAdapter(NamedParameterJdbcTemplate jdbc){this.jdbc=jdbc;}
    @Override public Optional<OutboxClaim> claimNext(Instant now, Instant leaseUntil){
        return jdbc.query("""
            WITH candidate AS (
              SELECT event_id FROM orders_outbox
              WHERE (status='PENDING' AND next_attempt_at<=:now)
                 OR (status='SENDING' AND lease_until<=:now)
              ORDER BY next_attempt_at,created_at,event_id LIMIT 1 FOR UPDATE SKIP LOCKED
            )
            UPDATE orders_outbox o SET status='SENDING', attempts=o.attempts+1,
                lease_token=:lease, lease_until=:until, updated_at=:now
            FROM candidate WHERE o.event_id=candidate.event_id RETURNING o.*
            """,Map.of("now",ts(now),"lease",UUID.randomUUID(),"until",ts(leaseUntil)),
                (rs,n)->new OutboxClaim(new OrderEvent(rs.getObject("event_id",UUID.class),
                    rs.getInt("order_id"),EventType.valueOf(rs.getString("event_type")),
                    rs.getLong("recipient_telegram_id")),rs.getObject("lease_token",UUID.class),
                    rs.getInt("attempts"))).stream().findFirst();
    }
    @Override public void markDelivered(OutboxClaim claim,Instant now){
        jdbc.update("""
            UPDATE orders_outbox SET status='DELIVERED', delivered_at=:now, updated_at=:now,
                lease_token=NULL, lease_until=NULL, next_attempt_at=NULL, error_code=NULL
            WHERE event_id=:id AND status='SENDING' AND lease_token=:lease
            """,Map.of("id",claim.event().eventId(),"lease",claim.leaseToken(),"now",ts(now)));
    }
    @Override public void markFailed(OutboxClaim claim,String code,Instant now){
        jdbc.update("""
            UPDATE orders_outbox SET status='FAILED', updated_at=:now, error_code=:code,
                lease_token=NULL,lease_until=NULL,next_attempt_at=NULL
            WHERE event_id=:id AND status='SENDING' AND lease_token=:lease
            """,Map.of("id",claim.event().eventId(),"lease",claim.leaseToken(),"now",ts(now),"code",code));
    }
    @Override public void reschedule(OutboxClaim claim,String code,Instant next){
        jdbc.update("""
            UPDATE orders_outbox SET status='PENDING',updated_at=CURRENT_TIMESTAMP,
                error_code=:code,lease_token=NULL,lease_until=NULL,next_attempt_at=:next
            WHERE event_id=:id AND status='SENDING' AND lease_token=:lease
            """,Map.of("id",claim.event().eventId(),"lease",claim.leaseToken(),"code",code,"next",ts(next)));
    }
    private static OffsetDateTime ts(Instant t){return OffsetDateTime.ofInstant(t,ZoneOffset.UTC);}
}
