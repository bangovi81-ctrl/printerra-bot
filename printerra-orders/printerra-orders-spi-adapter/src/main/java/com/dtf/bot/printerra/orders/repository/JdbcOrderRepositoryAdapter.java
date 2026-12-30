package com.dtf.bot.printerra.orders.repository;

import com.dtf.bot.printerra.orders.enums.*;
import com.dtf.bot.printerra.orders.exception.OrderAlreadyExistsException;
import com.dtf.bot.printerra.orders.exception.OrderConflictException;
import com.dtf.bot.printerra.orders.model.*;
import com.dtf.bot.printerra.orders.spi.OrderRepositoryPort;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;

public class JdbcOrderRepositoryAdapter implements OrderRepositoryPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final TransactionTemplate write;
    private final TransactionTemplate read;
    public JdbcOrderRepositoryAdapter(NamedParameterJdbcTemplate jdbc, PlatformTransactionManager tx) {
        this.jdbc=jdbc; this.write=new TransactionTemplate(tx);
        read = new TransactionTemplate(tx);
        read.setReadOnly(true);
        read.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
    }
    private static final RowMapper<Order> ORDER = (rs,n) -> new Order(
            rs.getInt("order_id"), rs.getObject("creation_event_id", UUID.class),
            rs.getObject("creator_user_id", UUID.class), rs.getLong("creator_telegram_id"),
            rs.getLong("executor_telegram_id"), rs.getString("phone"),
            PickupPoint.valueOf(rs.getString("pickup_point")), rs.getString("description"),
            OrderStatus.valueOf(rs.getString("status")), UploadMode.valueOf(rs.getString("upload_mode")),
            rs.getInt("file_count"), rs.getLong("version"), rs.getBoolean("callback_started"),
            instant(rs,"created_at"), instant(rs,"updated_at"),
            OrderCategory.valueOf(rs.getString("category")), ProductType.valueOf(rs.getString("product_type")),
            rs.getString("product_name"), PaymentStatus.valueOf(rs.getString("payment_status")));
    private static final RowMapper<OrderFile> FILE = (rs,n) -> new OrderFile(
            rs.getObject("file_id", UUID.class), rs.getInt("order_id"), rs.getInt("file_index"),
            rs.getString("storage_path"), rs.getString("original_name"),
            rs.getLong("size_bytes"), rs.getString("print_size"),
            MugPosition.valueOf(rs.getString("mug_position")), rs.getString("comment"));

    @Override public OrderAggregate create(OrderAggregate aggregate, OrderEvent createdEvent) {
        return write.execute(tx -> {
            Order order = aggregate.order();
            int inserted = jdbc.update("""
                INSERT INTO orders (order_id, creation_event_id, creator_user_id, creator_telegram_id,
                  executor_telegram_id, phone, pickup_point, description, status, upload_mode,
                  file_count, version, callback_started, created_at, updated_at,
                  category, product_type, product_name, payment_status)
                VALUES (:id,:creation,:creator,:creatorTg,:executor,:phone,:pickup,:description,
                  :status,:mode,:count,:version,:started,:created,:updated,
                  :category,:productType,:productName,:paymentStatus)
                ON CONFLICT (order_id) DO NOTHING
                """, parameters(order));
            if (inserted != 1) throw new OrderAlreadyExistsException("Заказ уже существует");
            for (OrderFile f : aggregate.files()) {
                jdbc.update("""
                    INSERT INTO order_files (file_id, order_id, file_index, storage_path, original_name, size_bytes, print_size, mug_position, comment)
                    VALUES (:file,:order,:index,:path,:name,:bytes,:size,:position,:comment)
                    """, Map.of("file",f.fileId(),"order",f.orderId(),"index",f.fileIndex(),"path",f.storagePath(),
                        "name",f.originalName(),"bytes",f.sizeBytes(),"size",f.printSize(),"position",f.mugPosition().name(),"comment",f.comment()));
            }
            insertEvent(createdEvent, order.createdAt());
            return aggregate;
        });
    }

    @Override public Optional<OrderAggregate> findById(int id) {
        return read.execute(tx -> jdbc.query("SELECT * FROM orders WHERE order_id=:id",Map.of("id",id),ORDER)
                .stream().findFirst().map(this::aggregate));
    }

    @Override public OrderPage list(OrderStatus status, int offset, int size) {
        return read.execute(tx -> {
            String where = status == null ? "" : " WHERE status=:status";
            Map<String,Object> params = new HashMap<>();
            if (status != null) params.put("status",status.name());
            Long count=jdbc.queryForObject("SELECT COUNT(*) FROM orders"+where,params,Long.class);
            params.put("limit",size);params.put("offset",offset);
            var rows=jdbc.query("SELECT * FROM orders"+where+
                    " ORDER BY created_at DESC, order_id DESC LIMIT :limit OFFSET :offset",params,ORDER);
            return new OrderPage(rows.stream().map(this::aggregate).toList(),count == null ? 0 : count);
        });
    }

    @Override public OrderAggregate update(OrderAggregate expected, Order replacement, OrderEvent event) {
        return updateWithFiles(expected, replacement, expected.files(), event);
    }
    @Override public OrderAggregate updateWithFiles(OrderAggregate expected, Order replacement, List<OrderFile> files, OrderEvent event) {
        if (files.size()!=expected.files().size()) throw new IllegalArgumentException("File count changed");
        for (int i=0;i<files.size();i++) {
            var a=expected.files().get(i);var b=files.get(i);
            if (!a.fileId().equals(b.fileId()) || a.orderId()!=b.orderId() || a.fileIndex()!=b.fileIndex()
                    || !a.storagePath().equals(b.storagePath()) || !a.originalName().equals(b.originalName()) || a.sizeBytes()!=b.sizeBytes())
                throw new IllegalArgumentException("File identity changed");
        }
        return write.execute(tx -> {
            Map<String,Object> p=parameters(replacement);
            p.put("expectedVersion",expected.order().version());
            int changed=jdbc.update("""
                UPDATE orders SET phone=:phone, pickup_point=:pickup, description=:description,
                    status=:status, version=:version, callback_started=:started, updated_at=:updated,
                    category=:category, product_type=:productType, product_name=:productName, payment_status=:paymentStatus
                WHERE order_id=:id AND creation_event_id=:creation AND version=:expectedVersion
                """,p);
            if (changed != 1) throw new OrderConflictException("Заказ изменился. Обновите данные.");
            for (int i=0;i<files.size();i++) {
                var f=files.get(i);
                if (f.equals(expected.files().get(i))) continue;
                int fileChanged=jdbc.update("""
                    UPDATE order_files SET print_size=:size, mug_position=:position, comment=:comment
                    WHERE file_id=:file AND order_id=:order
                    """,Map.of("size",f.printSize(),"position",f.mugPosition().name(),"comment",f.comment(),
                        "file",f.fileId(),"order",f.orderId()));
                if(fileChanged!=1) throw new OrderConflictException("Заказ изменился. Обновите данные.");
            }
            if (event != null) insertEvent(event,replacement.updatedAt());
            return new OrderAggregate(replacement,files);
        });
    }

    @Override public void delete(OrderAggregate expected) {
        write.executeWithoutResult(tx -> {
            Order o=expected.order();
            int changed=jdbc.update("DELETE FROM orders WHERE order_id=:id AND creation_event_id=:creation AND version=:version",
                    Map.of("id",o.orderId(),"creation",o.creationEventId(),"version",o.version()));
            if(changed!=1) throw new OrderConflictException("Заказ изменился. Обновите данные.");
        });
    }

    private OrderAggregate aggregate(Order order) {
        return new OrderAggregate(order, jdbc.query("SELECT * FROM order_files WHERE order_id=:id ORDER BY file_index",
                Map.of("id",order.orderId()),FILE));
    }
    private void insertEvent(OrderEvent event, Instant now) {
        jdbc.update("""
            INSERT INTO orders_outbox (event_id, order_id, event_type, recipient_telegram_id, status, attempts,
                created_at, updated_at, next_attempt_at)
            VALUES (:id,:order,:type,:recipient,'PENDING',0,:now,:now,:now)
            """,Map.of("id",event.eventId(),"order",event.orderId(),"type",event.type().name(),
                "recipient",event.recipientTelegramId(),"now",timestamp(now)));
    }
    private Map<String,Object> parameters(Order o) {
        Map<String,Object> p=new HashMap<>();
        p.put("id",o.orderId());p.put("creation",o.creationEventId());p.put("creator",o.creatorUserId());
        p.put("creatorTg",o.creatorTelegramId());p.put("executor",o.executorTelegramId());p.put("phone",o.phone());
        p.put("pickup",o.pickupPoint().name());p.put("description",o.description());p.put("status",o.status().name());
        p.put("mode",o.uploadMode().name());p.put("count",o.fileCount());p.put("version",o.version());
        p.put("started",o.callbackStarted());p.put("created",timestamp(o.createdAt()));p.put("updated",timestamp(o.updatedAt()));
        p.put("category",o.category().name());p.put("productType",o.productType().name());
        p.put("productName",o.productName());p.put("paymentStatus",o.paymentStatus().name());
        return p;
    }
    private static Instant instant(ResultSet rs,String field)throws SQLException{
        return rs.getObject(field,OffsetDateTime.class).toInstant();
    }
    private static OffsetDateTime timestamp(Instant time){return OffsetDateTime.ofInstant(time,ZoneOffset.UTC);}
}
