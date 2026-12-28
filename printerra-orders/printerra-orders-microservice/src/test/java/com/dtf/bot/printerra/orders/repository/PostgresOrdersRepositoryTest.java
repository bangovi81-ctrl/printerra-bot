package com.dtf.bot.printerra.orders.repository;
import com.dtf.bot.printerra.orders.enums.*;
import com.dtf.bot.printerra.orders.model.*;
import com.dtf.bot.printerra.orders.exception.*;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
@EnabledIfEnvironmentVariable(named="ORDERS_TEST_DB_URL",matches="jdbc:postgresql:.*")
class PostgresOrdersRepositoryTest {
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
                    OrderStatus.OPEN,UploadMode.SINGLE_IMAGE,1,0,false,now,now);
            var aggregate=new OrderAggregate(order,List.of(new OrderFile(fileId,12345,0,fileId+".blob","x.png",10,"A3")));
            var event=new OrderEvent(eventId,12345,EventType.ORDER_CREATED,202);
            repo.create(aggregate,event);
            assertThrows(OrderAlreadyExistsException.class,()->repo.create(aggregate,event));
            assertEquals(1,repo.list(OrderStatus.OPEN,0,10).total());
            assertEquals(1,repo.findById(12345).orElseThrow().files().size());
            var first=outbox.claimNext(now,now.plusSeconds(120)).orElseThrow();
            assertEquals(event,first.event());assertTrue(outbox.claimNext(now.plusSeconds(1),now.plusSeconds(121)).isEmpty());
            var second=outbox.claimNext(now.plusSeconds(120),now.plusSeconds(240)).orElseThrow();
            outbox.markDelivered(first,now.plusSeconds(121));
            outbox.markDelivered(second,now.plusSeconds(122));
            Order closed=new Order(order.orderId(),eventId,order.creatorUserId(),101,202,order.phone(),order.pickupPoint(),
                    order.description(),OrderStatus.CLOSED,order.uploadMode(),1,1,false,now,now.plusSeconds(123));
            var current=repo.update(aggregate,closed,new OrderEvent(UUID.randomUUID(),12345,EventType.ORDER_CLOSED,101));
            assertThrows(OrderConflictException.class,()->repo.delete(aggregate));
            assertEquals(EventType.ORDER_CLOSED,outbox.claimNext(now.plusSeconds(123),now.plusSeconds(243)).orElseThrow().event().type());
            repo.delete(current);assertTrue(repo.findById(12345).isEmpty());
            assertEquals(0L,jdbc.queryForObject("SELECT COUNT(*) FROM order_files",Long.class));
            assertEquals(2L,jdbc.queryForObject("SELECT COUNT(*) FROM orders_outbox",Long.class));
        }finally{jdbc.execute("DROP SCHEMA IF EXISTS "+schema+" CASCADE");}
    }
}
