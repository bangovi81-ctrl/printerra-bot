package com.dtf.bot.printerra.orders.service;

import com.dtf.bot.printerra.orders.api.OrdersApi;
import com.dtf.bot.printerra.orders.dto.OrderFileResponse;
import com.dtf.bot.printerra.orders.dto.OrderResponse;
import com.dtf.bot.printerra.orders.enums.OrderStatus;
import com.dtf.bot.printerra.orders.enums.PickupPoint;
import com.dtf.bot.printerra.orders.enums.UploadMode;
import com.dtf.bot.printerra.orders.enums.UserRole;
import com.dtf.bot.printerra.orders.exception.AccessDeniedException;
import com.dtf.bot.printerra.orders.exception.FileNotFoundException;
import com.dtf.bot.printerra.orders.model.Actor;
import com.dtf.bot.printerra.orders.model.DownloadFile;
import com.dtf.bot.printerra.orders.model.RegisteredUser;
import com.dtf.bot.printerra.orders.security.OrderAuthenticationService;
import com.dtf.bot.printerra.orders.spi.RegistrationPort;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public final class DownloadTicketSmokeChecks {
    private static final class TestClock extends Clock {
        Instant now = Instant.parse("2026-12-29T12:00:00Z");
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zone) { return this; }
        public Instant instant() { return now; }
    }
    public static void main(String[] args) throws Exception { runAll(); System.out.println("Download tickets smoke checks passed."); }
    public static void runAll() throws Exception {
        var clock = new TestClock();
        var actor = new Actor(UUID.randomUUID(), 101L, UserRole.USER);
        UUID fileId = UUID.randomUUID();
        var file = new OrderFileResponse(fileId,0,"print.png",3,null,"unused");
        var order = new OrderResponse(12345,"12345678",PickupPoint.IZMAIL,"DTF",OrderStatus.OPEN,
                UploadMode.SINGLE_IMAGE,1,101,202,clock.now,clock.now,List.of(file), OrderCategory.TEXTILE, ProductType.MENS_T_SHIRTS, "DTF shirt", PaymentStatus.UNPAID);
        OrdersApi orders = (OrdersApi) Proxy.newProxyInstance(OrdersApi.class.getClassLoader(),
                new Class<?>[]{OrdersApi.class}, (proxy, method, args) -> {
                    if (!actor.equals(args[0])) throw new AccessDeniedException("Invalid actor");
                    if ((int)args[1] != 12345) throw new FileNotFoundException("Wrong order");
                    return switch (method.getName()) {
                        case "get" -> order;
                        case "download" -> {
                            check(fileId.equals(args[2]),"Ticket bound to file");
                            yield new DownloadFile("print.png",3,new ByteArrayInputStream(new byte[]{1,2,3}));
                        }
                        default -> throw new AssertionError(method.getName());
                    };
                });
        boolean[] active = {true};
        var registration = new RegistrationPort() {
            public RegisteredUser getUserByTelegramId(long id) {
                return new RegisteredUser(actor.userId(),id,"Test",null,null,actor.role(),active[0]);
            }
            public Long getDefaultExecutorId(){ return 202L; }
        };
        var auth = new OrderAuthenticationService(token -> actor, registration);
        var tickets = new DownloadTicketService(orders, auth, clock);
        var response = tickets.issue(actor,12345,fileId);
        String key = response.path().substring(response.path().lastIndexOf('/')+1);
        check(key.matches("[A-Za-z0-9_-]{43}") && response.expiresInSeconds()==300,"Opaque capability and TTL");
        for (int i=0;i<2;i++) {
            try(var stream = tickets.redeem(key).stream()) {
                check(Arrays.equals(stream.readAllBytes(),new byte[]{1,2,3}),"Original bytes, retry allowed");
            }
        }
        expect(FileNotFoundException.class,()->tickets.issue(actor,12345,UUID.randomUUID()));
        expect(FileNotFoundException.class,()->tickets.redeem("a".repeat(43)));
        active[0]=false;
        expect(AccessDeniedException.class,()->tickets.redeem(key));
        active[0]=true;
        clock.now=clock.now.plusSeconds(300);
        expect(FileNotFoundException.class,()->tickets.redeem(key));
    }
    private static void check(boolean condition,String message) { if(!condition)throw new AssertionError(message); }
    private static void expect(Class<? extends Throwable> type,Runnable test) {
        try{test.run();}catch(Throwable error){if(type.isInstance(error))return;throw error;}
        throw new AssertionError("Expected "+type.getName());
    }
}
