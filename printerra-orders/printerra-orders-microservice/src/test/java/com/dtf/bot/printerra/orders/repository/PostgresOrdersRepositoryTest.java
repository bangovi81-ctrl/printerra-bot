package com.dtf.bot.printerra.orders.repository;

import com.dtf.bot.printerra.orders.enums.*;
import com.dtf.bot.printerra.orders.exception.OrderAlreadyExistsException;
import com.dtf.bot.printerra.orders.exception.OrderConflictException;
import com.dtf.bot.printerra.orders.model.Order;
import com.dtf.bot.printerra.orders.model.OrderAggregate;
import com.dtf.bot.printerra.orders.model.OrderEvent;
import com.dtf.bot.printerra.orders.model.OrderFile;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.time.Instant;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="ORDERS_TEST_DB_URL",matches="jdbc:postgresql:.*")
class PostgresOrdersRepositoryTest {
    @Test void migrateExistingOrderWithoutInventingPayment(){
        String schema="orders_legacy_"+UUID.randomUUID().toString().replace("-","");
        var ds=new DriverManagerDataSource(System.getenv("ORDERS_TEST_DB_URL"),System.getenv("ORDERS_TEST_DB_USER"),System.getenv("ORDERS_TEST_DB_PASSWORD"));
        var props=new Properties();props.setProperty("currentSchema",schema);ds.setConnectionProperties(props);
        var jdbc=new JdbcTemplate(ds);
        try {
            var config=Flyway.configure().dataSource(ds).schemas(schema).defaultSchema(schema).locations("classpath:db/migration");
            config.target("2").load().migrate();
            jdbc.update("""
                INSERT INTO orders (order_id,creation_event_id,creator_user_id,creator_telegram_id,executor_telegram_id,
                  phone,pickup_point,description,status,upload_mode,file_count,version,callback_started,created_at,updated_at)
                VALUES (54321,?,?,101,202,'12345678','IZMAIL','Legacy','OPEN','OTHER',1,0,false,now(),now())
                """,UUID.randomUUID(),UUID.randomUUID());
            jdbc.update("INSERT INTO order_files (file_id,order_id,file_index,storage_path,original_name,size_bytes,print_size) VALUES (?,54321,0,'legacy.blob','legacy.png',10,'A4')",UUID.randomUUID());
            Flyway.configure().dataSource(ds).schemas(schema).defaultSchema(schema).locations("classpath:db/migration").load().migrate();
            var repo=new JdbcOrderRepositoryAdapter(new NamedParameterJdbcTemplate(ds),new DataSourceTransactionManager(ds));
            var legacy=repo.findById(54321).orElseThrow().order();
            assertEquals(OrderCategory.UNSPECIFIED,legacy.category());
            assertEquals(ProductType.UNSPECIFIED,legacy.productType());
            assertEquals("",legacy.productName());
            assertEquals(PaymentStatus.UNSPECIFIED,legacy.paymentStatus());
            assertEquals(OrderStatus.OPEN,legacy.status());
            var legacyFile=repo.findById(54321).orElseThrow().files().getFirst();
            assertEquals("A4",legacyFile.printSize());
            assertEquals(MugPosition.UNSPECIFIED,legacyFile.mugPosition());
            assertEquals("",legacyFile.comment());
            assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->jdbc.update(
                "UPDATE orders SET category='TEXTILE',product_type='MUGS',product_name='Mug' WHERE order_id=54321"));
        }finally{jdbc.execute("DROP SCHEMA IF EXISTS "+schema+" CASCADE");}
    }
    @Test void createUpdateOutboxDeleteAndLease(){
        String schema="orders_test_"+UUID.randomUUID().toString().replace("-","");
        var ds=new DriverManagerDataSource(System.getenv("ORDERS_TEST_DB_URL"),System.getenv("ORDERS_TEST_DB_USER"),System.getenv("ORDERS_TEST_DB_PASSWORD"));
        var props=new Properties();props.setProperty("currentSchema",schema);ds.setConnectionProperties(props);
        var jdbc=new JdbcTemplate(ds);var named=new NamedParameterJdbcTemplate(ds);
        try{
            Flyway.configure().dataSource(ds).schemas(schema).defaultSchema(schema).locations("classpath:db/migration").load().migrate();
            var repo=new JdbcOrderRepositoryAdapter(named,new DataSourceTransactionManager(ds));var outbox=new JdbcOutboxRepositoryAdapter(named);
            Instant now=Instant.parse("2026-12-28T10:00:00Z");UUID eventId=UUID.randomUUID(),fileId=UUID.randomUUID();
            Order order=new Order(12345,eventId,UUID.randomUUID(),101,202,"+37369123456",PickupPoint.IZMAIL,"DTF",
                    OrderStatus.OPEN,UploadMode.SINGLE_IMAGE,1,0,false,now,now, OrderCategory.TEXTILE, ProductType.MENS_T_SHIRTS, "DTF shirt", PaymentStatus.UNPAID);
            var aggregate=new OrderAggregate(order,List.of(new OrderFile(fileId,12345,0,fileId+".blob","x.png",10,"A3")));
            var event=new OrderEvent(eventId,12345,EventType.ORDER_CREATED,202);
            repo.create(aggregate,event);
            assertThrows(OrderAlreadyExistsException.class,()->repo.create(aggregate,event));
            assertEquals(1,repo.list(OrderStatus.OPEN,0,10).total());
            var stored=repo.findById(12345).orElseThrow();
            assertEquals(1,stored.files().size());
            assertEquals(ProductType.MENS_T_SHIRTS,stored.order().productType());
            assertEquals(PaymentStatus.UNPAID,stored.order().paymentStatus());
            assertEquals("DTF shirt",stored.order().productName());
            var first=outbox.claimNext(now,now.plusSeconds(120)).orElseThrow();
            assertEquals(event,first.event());assertTrue(outbox.claimNext(now.plusSeconds(1),now.plusSeconds(121)).isEmpty());
            var second=outbox.claimNext(now.plusSeconds(120),now.plusSeconds(240)).orElseThrow();
            outbox.markDelivered(first,now.plusSeconds(121));
            outbox.markDelivered(second,now.plusSeconds(122));
            Order closed=new Order(order.orderId(),eventId,order.creatorUserId(),101,202,order.phone(),order.pickupPoint(),
                    order.description(),OrderStatus.CLOSED,order.uploadMode(),1,1,false,now,now.plusSeconds(123), OrderCategory.SUBLIMATION, ProductType.MUGS, "White mug", PaymentStatus.PAID);
            var updatedFile=new OrderFile(fileId,12345,0,fileId+".blob","x.png",10,"HEIGHT:85",MugPosition.BEHIND_HANDLE,"Print here");
            var current=repo.updateWithFiles(aggregate,closed,List.of(updatedFile),new OrderEvent(UUID.randomUUID(),12345,EventType.ORDER_CLOSED,101));
            assertEquals(updatedFile,repo.findById(12345).orElseThrow().files().getFirst());
            assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->jdbc.update("UPDATE order_files SET print_size='A4' WHERE order_id=12345"));
            var updated=repo.findById(12345).orElseThrow().order();
            assertEquals(OrderCategory.SUBLIMATION,updated.category());
            assertEquals(ProductType.MUGS,updated.productType());
            assertEquals("White mug",updated.productName());
            assertEquals(PaymentStatus.PAID,updated.paymentStatus());
            assertThrows(OrderConflictException.class,()->repo.delete(aggregate));
            assertEquals(EventType.ORDER_CLOSED,outbox.claimNext(now.plusSeconds(123),now.plusSeconds(243)).orElseThrow().event().type());
            repo.delete(current);assertTrue(repo.findById(12345).isEmpty());
            assertEquals(0L,jdbc.queryForObject("SELECT COUNT(*) FROM order_files",Long.class));
            assertEquals(2L,jdbc.queryForObject("SELECT COUNT(*) FROM orders_outbox",Long.class));
        }finally{jdbc.execute("DROP SCHEMA IF EXISTS "+schema+" CASCADE");}
    }
}
