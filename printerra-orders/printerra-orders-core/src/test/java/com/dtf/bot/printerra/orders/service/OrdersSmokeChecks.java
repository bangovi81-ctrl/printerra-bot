package com.dtf.bot.printerra.orders.service;

import com.dtf.bot.printerra.orders.dto.*;
import com.dtf.bot.printerra.orders.enums.*;
import com.dtf.bot.printerra.orders.exception.*;
import com.dtf.bot.printerra.orders.mapper.OrderMapper;
import com.dtf.bot.printerra.orders.mapper.PrintSizeMapper;
import com.dtf.bot.printerra.orders.model.*;
import com.dtf.bot.printerra.orders.security.OrderAccessPolicy;
import com.dtf.bot.printerra.orders.security.OrderAuthenticationService;
import com.dtf.bot.printerra.orders.spi.FileStoragePort;
import com.dtf.bot.printerra.orders.spi.OrderRepositoryPort;
import com.dtf.bot.printerra.orders.spi.OutboxRepositoryPort;
import com.dtf.bot.printerra.orders.spi.RegistrationPort;
import com.dtf.bot.printerra.orders.validation.OrderValidator;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;

public final class OrdersSmokeChecks {
    private static final Clock CLOCK=Clock.fixed(Instant.parse("2026-12-28T10:00:00Z"),ZoneOffset.UTC);
    private static final Actor CREATOR=new Actor(UUID.randomUUID(),101L,UserRole.USER);
    private static final Actor EXECUTOR=new Actor(UUID.randomUUID(),202L,UserRole.EXECUTOR);
    private static final Actor OTHER=new Actor(UUID.randomUUID(),303L,UserRole.USER);
    public static void main(String[] args){runAll();System.out.println("Orders core smoke checks passed");}
    public static void runAll(){
        var db=new FakeRepo();var storage=new FakeStorage();var sizes=new PrintSizeMapper();
        var validator=new OrderValidator(sizes,50,20000000,200000000);
        RegistrationPort registration=new RegistrationPort(){
            public Long getDefaultExecutorId(){return 202L;}
            public RegisteredUser getUserByTelegramId(long id){
                Actor a=id==101?CREATOR:id==202?EXECUTOR:OTHER;
                return new RegisteredUser(a.userId(),a.telegramId(),"Demo",null,null,a.role(),true);
            }
        };
        var auth=new OrderAuthenticationService(token-> {
            if(!"signed-test".equals(token))throw new InvalidTokenException("invalid");
            return CREATOR;
        },registration);
        check(auth.authenticate("Bearer signed-test").equals(CREATOR),"JWT identity, current registration");
        expect(InvalidTokenException.class,()->auth.authenticate("Bearer forged"));
        var policy=new OrderAccessPolicy();var mapper=new OrderMapper(sizes);
        var service=new OrderService(db,storage,registration,policy,validator,mapper,CLOCK);
        var internal=new InternalOrderService(db,auth,policy,validator,CLOCK);
        var upload=new UploadPart("../design.cdr",3,()->new ByteArrayInputStream(new byte[]{1,2,3}));
        SizeRequest a3=new SizeRequest(ImageSize.A3,null,null,null,"Front logo");
        var request=new CreateOrderRequest(12345,"+373 69123456",PickupPoint.IZMAIL,"DTF",UploadMode.SINGLE_IMAGE,1,List.of(a3), OrderCategory.TEXTILE, ProductType.MENS_T_SHIRTS, "DTF shirt", PaymentStatus.UNPAID);
        var created=service.create(CREATOR,request,List.of(upload));
        check(created.status()==OrderStatus.OPEN&&created.files().size()==1&&created.executorTelegramId()==202,"Created OPEN assigned");
        check(created.files().getFirst().originalName().equals("design.cdr"),"Safe filename");
        check(created.files().getFirst().comment().equals("Front logo") && created.files().getFirst().mugPosition()==MugPosition.NOT_APPLICABLE,
                "Textile comment retained; no mug positioning");
        check(created.category()==OrderCategory.TEXTILE && created.productType()==ProductType.MENS_T_SHIRTS
                && created.productName().equals("DTF shirt") && created.paymentStatus()==PaymentStatus.UNPAID,
                "Product and payment in created response");
        check(Arrays.stream(ProductType.values()).filter(x->x.category()==OrderCategory.TEXTILE).count()==15
                && Arrays.stream(ProductType.values()).filter(x->x.category()==OrderCategory.SUBLIMATION).count()==17,
                "All category options");
        int writes=storage.blobs.size();
        expect(InvalidOrderException.class,()->service.create(CREATOR,new CreateOrderRequest(
                12399,"12345678",PickupPoint.IZMAIL,"DTF",UploadMode.OTHER,1,null,
                OrderCategory.TEXTILE,ProductType.MUGS,"Wrong category",PaymentStatus.PAID),List.of(upload)));
        expect(InvalidOrderException.class,()->service.create(CREATOR,new CreateOrderRequest(
                12399,"12345678",PickupPoint.IZMAIL,"DTF",UploadMode.OTHER,1,null,
                OrderCategory.SUBLIMATION,ProductType.MUGS," ",PaymentStatus.PAID),List.of(upload)));
        expect(InvalidOrderException.class,()->service.create(CREATOR,new CreateOrderRequest(
                12399,"12345678",PickupPoint.IZMAIL,"DTF",UploadMode.OTHER,1,null,
                OrderCategory.SUBLIMATION,ProductType.MUGS,"Mug",null),List.of(upload)));
        expect(InvalidOrderException.class,()->service.create(CREATOR,new CreateOrderRequest(
                12399,"12345678",PickupPoint.IZMAIL,"DTF",UploadMode.OTHER,1,null,
                OrderCategory.UNSPECIFIED,ProductType.UNSPECIFIED,"Mug",PaymentStatus.PAID),List.of(upload)));
        check(storage.blobs.size()==writes,"Validation precedes storage");
        expect(AccessDeniedException.class,()->service.edit(OTHER,12345,new EditOrderRequest(null,null,null,null,null,null,PaymentStatus.PAID)));
        expect(InvalidOrderException.class,()->service.edit(CREATOR,12345,new EditOrderRequest(null,null,null,null,null,null,PaymentStatus.UNSPECIFIED)));
        expect(InvalidOrderException.class,()->service.edit(CREATOR,12345,new EditOrderRequest(null,null,null,OrderCategory.SUBLIMATION,null,null,null)));
        expect(InvalidOrderException.class,()->service.edit(CREATOR,12345,new EditOrderRequest(null,null,null,OrderCategory.SUBLIMATION,ProductType.MUGS,"Mug",PaymentStatus.PAID)));
        var paid=service.edit(CREATOR,12345,new EditOrderRequest(null,null,null,OrderCategory.SUBLIMATION,ProductType.MUGS," White mug ",PaymentStatus.PAID,
                List.of(new SizeRequest(ImageSize.HEIGHT_MM,null,85,MugPosition.BEHIND_HANDLE,"Right-hand mug"))));
        var mug=paid.files().getFirst();
        check(mug.size().heightMm()==85 && mug.size().widthMm()==null && mug.mugPosition()==MugPosition.BEHIND_HANDLE
                && mug.comment().equals("Right-hand mug") && mug.fileId().equals(created.files().getFirst().fileId()),
                "Category change updates attachment metadata, not file identity");
        check(paid.status()==OrderStatus.OPEN && paid.paymentStatus()==PaymentStatus.PAID
                && paid.category()==OrderCategory.SUBLIMATION && paid.productType()==ProductType.MUGS
                && paid.productName().equals("White mug"),"Update product and payment independently of production");
        check(service.list(CREATOR,null,0).orders().getFirst().paymentStatus()==PaymentStatus.PAID,"Payment appears in list");

        check(created.files().getFirst().size().widthMm()==297,"A3 dimensions");
        check(db.events.size()==1&&db.events.getFirst().recipientTelegramId()==202,"Transactional event contract");
        UUID creationId=db.events.getFirst().eventId();
        expect(OrderAlreadyExistsException.class,()->service.create(CREATOR,request,List.of(upload)));
        expect(InvalidOrderException.class,()->service.create(CREATOR,
                new CreateOrderRequest(12346,"123",PickupPoint.IZMAIL,"DTF",UploadMode.SINGLE_IMAGE,1,List.of(a3), OrderCategory.TEXTILE, ProductType.MENS_T_SHIRTS, "DTF shirt", PaymentStatus.UNPAID),List.of(upload)));
        expect(InvalidOrderException.class,()->service.create(CREATOR,
                new CreateOrderRequest(12346,"12345678",PickupPoint.IZMAIL,"DTF",UploadMode.MULTIPLE_IMAGES,2,List.of(a3), OrderCategory.TEXTILE, ProductType.MENS_T_SHIRTS, "DTF shirt", PaymentStatus.UNPAID),List.of(upload,upload)));
        expect(InvalidOrderException.class,()->service.create(CREATOR,
                new CreateOrderRequest(12346,"12345678",PickupPoint.IZMAIL,"DTF",UploadMode.SINGLE_IMAGE,1,List.of(new SizeRequest(ImageSize.CUSTOM,0,20)), OrderCategory.TEXTILE, ProductType.MENS_T_SHIRTS, "DTF shirt", PaymentStatus.UNPAID),List.of(upload)));
        var multi=service.create(CREATOR,new CreateOrderRequest(12346,"12345678",PickupPoint.MUNCESTI,
                "Multi",UploadMode.MULTIPLE_IMAGES,2,List.of(a3,new SizeRequest(ImageSize.CUSTOM,120,300)), OrderCategory.TEXTILE, ProductType.MENS_T_SHIRTS, "DTF shirt", PaymentStatus.UNPAID),List.of(upload,upload));
        check(multi.files().size()==2&&multi.files().get(1).size().heightMm()==300,"Multi/custom");
        var other=service.create(CREATOR,new CreateOrderRequest(12347,"12345678",PickupPoint.MUNCESTI,
                "Other",UploadMode.OTHER,1,null, OrderCategory.TEXTILE, ProductType.MENS_T_SHIRTS, "DTF shirt", PaymentStatus.UNPAID),List.of(upload));
        check(other.files().getFirst().size().format()==ImageSize.NOT_APPLICABLE,"Other uses explicit size");
        check(service.get(OTHER,12345).orderId()==12345,"Staff can read shared queue");
        expect(AccessDeniedException.class,()->service.edit(OTHER,12345,new EditOrderRequest(null,null,"Forbidden", null, null, null, null)));
        check(service.edit(CREATOR,12345,new EditOrderRequest(null,PickupPoint.MUNCESTI,"New details", null, null, null, null)).pickupPoint()==PickupPoint.MUNCESTI,"Creator can edit");
        expect(AccessDeniedException.class,()->service.changeStatus(CREATOR,12345,new StatusRequest(OrderStatus.CLOSED)));
        expect(AccessDeniedException.class,()->internal.start(12345,new StartOrderRequest(creationId,303L)));
        expect(OrderConflictException.class,()->internal.start(12345,new StartOrderRequest(UUID.randomUUID(),202L)));
        check(internal.start(12345,new StartOrderRequest(creationId,202L)).status()==OrderStatus.IN_PROGRESS,"Executor button");
        check(internal.start(12345,new StartOrderRequest(creationId,202L)).status()==OrderStatus.IN_PROGRESS,"Idempotent button");
        int eventCount=db.events.size();
        service.changeStatus(EXECUTOR,12345,new StatusRequest(OrderStatus.CLOSED));
        check(db.events.size()==eventCount+1&&db.events.getLast().recipientTelegramId()==101
                &&db.events.getLast().type()==EventType.ORDER_CLOSED,"Close notifies creator");
        service.changeStatus(EXECUTOR,12345,new StatusRequest(OrderStatus.CLOSED));
        check(db.events.size()==eventCount+1,"No duplicate close event");
        expect(OrderConflictException.class,()->internal.start(12345,new StartOrderRequest(creationId,202L)));
        service.changeStatus(EXECUTOR,12345,new StatusRequest(OrderStatus.OPEN));
        var preserved=service.get(CREATOR,12345);
        check(preserved.files().getFirst().mugPosition()==MugPosition.BEHIND_HANDLE && preserved.files().getFirst().comment().equals("Right-hand mug")
                && preserved.paymentStatus()==PaymentStatus.PAID && preserved.productType()==ProductType.MUGS
                && preserved.productName().equals("White mug"),"Production transitions preserve payment and product");
        var unpaid=service.edit(EXECUTOR,12345,new EditOrderRequest(null,null,null,null,null,null,PaymentStatus.UNPAID));
        check(unpaid.status()==OrderStatus.OPEN && unpaid.paymentStatus()==PaymentStatus.UNPAID
                && unpaid.productName().equals("White mug"),"Payment-only edit");

        expect(OrderConflictException.class,()->internal.start(12345,new StartOrderRequest(creationId,202L)));
        for(int i=12348;i<=12358;i++)service.create(CREATOR,
                new CreateOrderRequest(i,"12345678",PickupPoint.IZMAIL,"Other",UploadMode.OTHER,1,null, OrderCategory.TEXTILE, ProductType.MENS_T_SHIRTS, "DTF shirt", PaymentStatus.UNPAID),List.of(upload));
        var page=service.list(CREATOR,OrderStatus.OPEN,0);
        check(page.orders().size()==10&&page.hasNext()&&page.totalElements()==14,"10 per page");
        check(service.list(CREATOR,OrderStatus.OPEN,1).orders().size()==4,"Next page");
        expect(AccessDeniedException.class,()->service.delete(OTHER,12345));
        service.delete(CREATOR,12345);
        expect(OrderNotFoundException.class,()->service.get(CREATOR,12345));
        service.create(CREATOR,request,List.of(upload));
        expect(OrderConflictException.class,()->internal.start(12345,new StartOrderRequest(creationId,202L)));
        check(storage.blobs.size()==db.rows.values().stream().mapToInt(x->x.files().size()).sum(),"Deletion removed owned file");
        // Outbox call retries the same event UUID, not a fresh one.
        var outbox=new FakeOutbox(db.events.getFirst());
        var delivery=new OutboxDeliveryService(outbox,event-> {
            check(event.eventId().equals(creationId),"Stable event ID");
            if(outbox.retry==0)throw new NotificationPublishException("TRANSPORT",false);
        },CLOCK);
        check(delivery.deliverNext()&&outbox.retry==1,"Retry after notification network error");
        check(delivery.deliverNext()&&outbox.delivered,"Notification accepted");

        // Category-aware file validation, including each image in a multi-file request.
        var sublimationDb=new FakeRepo();var sublimationStorage=new FakeStorage();
        var sublimation=new OrderService(sublimationDb,sublimationStorage,registration,policy,validator,mapper,CLOCK);
        var rejected=List.of(
                new SizeRequest(ImageSize.A4,null,null,MugPosition.OPPOSITE_HANDLE,""),
                new SizeRequest(ImageSize.HEIGHT_MM,null,0,MugPosition.OPPOSITE_HANDLE,""),
                new SizeRequest(ImageSize.HEIGHT_MM,30,80,MugPosition.OPPOSITE_HANDLE,""),
                new SizeRequest(ImageSize.HEIGHT_MM,null,80,null,""),
                new SizeRequest(ImageSize.HEIGHT_MM,null,80,MugPosition.UNSPECIFIED,""),
                new SizeRequest(ImageSize.HEIGHT_MM,null,80,MugPosition.OPPOSITE_HANDLE,"x".repeat(1001)));
        for(var bad:rejected)expect(InvalidOrderException.class,()->sublimation.create(CREATOR,
                new CreateOrderRequest(12400,"12345678",PickupPoint.IZMAIL,"Mug",UploadMode.SINGLE_IMAGE,1,List.of(bad),
                        OrderCategory.SUBLIMATION,ProductType.MUGS,"White mug",PaymentStatus.PAID),List.of(upload)));
        check(sublimationStorage.blobs.isEmpty(),"Bad details are rejected before file writes");
        var multiMug=sublimation.create(CREATOR,new CreateOrderRequest(12400,"12345678",PickupPoint.IZMAIL,"Mug",
                UploadMode.MULTIPLE_IMAGES,2,List.of(new SizeRequest(ImageSize.HEIGHT_MM,null,85,MugPosition.OPPOSITE_HANDLE,"First"),
                        new SizeRequest(ImageSize.HEIGHT_MM,null,75,MugPosition.IN_FRONT_OF_HANDLE,"Second")),
                OrderCategory.SUBLIMATION,ProductType.THERMAL_MUGS,"Mug",PaymentStatus.PAID),List.of(upload,upload));
        check(multiMug.files().get(0).size().heightMm()==85 && multiMug.files().get(1).size().heightMm()==75
                && multiMug.files().get(0).mugPosition()==MugPosition.OPPOSITE_HANDLE
                && multiMug.files().get(1).mugPosition()==MugPosition.IN_FRONT_OF_HANDLE
                && multiMug.files().get(0).comment().equals("First") && multiMug.files().get(1).comment().equals("Second"),
                "Independent per-file height, comment, position");
        var bottle=sublimation.create(CREATOR,new CreateOrderRequest(12401,"12345678",PickupPoint.IZMAIL,"Bottle",UploadMode.OTHER,1,
                List.of(new SizeRequest(ImageSize.HEIGHT_MM,null,120,null,"")),
                OrderCategory.SUBLIMATION,ProductType.BOTTLES,"Bottle",PaymentStatus.UNPAID),List.of(upload));
        check(bottle.files().getFirst().mugPosition()==MugPosition.NOT_APPLICABLE && bottle.files().getFirst().size().heightMm()==120,
                "Sublimation OTHER requires height, non-mug no placement");
        expect(InvalidOrderException.class,()->sublimation.create(CREATOR,new CreateOrderRequest(12402,"12345678",PickupPoint.IZMAIL,"Bottle",UploadMode.OTHER,1,
                List.of(new SizeRequest(ImageSize.HEIGHT_MM,null,120,MugPosition.OPPOSITE_HANDLE,"")),
                OrderCategory.SUBLIMATION,ProductType.BOTTLES,"Bottle",PaymentStatus.UNPAID),List.of(upload)));
        var textileOther=sublimation.create(CREATOR,new CreateOrderRequest(12402,"12345678",PickupPoint.IZMAIL,"Other",UploadMode.OTHER,1,
                List.of(new SizeRequest(ImageSize.NOT_APPLICABLE,null,null,null,"Cutting line")),
                OrderCategory.TEXTILE,ProductType.MENS_T_SHIRTS,"Other",PaymentStatus.UNPAID),List.of(upload));
        check(textileOther.files().getFirst().comment().equals("Cutting line"),"Comment on textile OTHER");

        // Registration can choose an ADMIN without any configured/registered EXECUTOR.
        var admin=new Actor(UUID.randomUUID(),808L,UserRole.ADMIN);
        var adminDb=new FakeRepo();var adminStorage=new FakeStorage();
        RegistrationPort adminOnly=new RegistrationPort(){
            public Long getDefaultExecutorId(){return admin.telegramId();}
            public RegisteredUser getUserByTelegramId(long id){
                throw new AssertionError("Creation must not lookup a separate executor profile");
            }
        };
        var optional=new OrderService(adminDb,adminStorage,adminOnly,policy,validator,mapper,CLOCK);
        var adminOrder=optional.create(admin,request,List.of(upload));
        check(adminOrder.executorTelegramId()==808L&&adminOrder.status()==OrderStatus.OPEN,"Admin-only create");
        check(adminDb.events.getFirst().recipientTelegramId()==808L,"Creation notification to admin");
        var callbackAuth=new OrderAuthenticationService(token->admin,new RegistrationPort(){
            public Long getDefaultExecutorId(){return 808L;}
            public RegisteredUser getUserByTelegramId(long id){
                if(id!=808L)throw new AccessDeniedException("Wrong actor");
                return new RegisteredUser(admin.userId(),admin.telegramId(),"Admin",null,null,UserRole.ADMIN,true);
            }
        });
        var adminCallback=new InternalOrderService(adminDb,callbackAuth,policy,validator,CLOCK);
        check(adminCallback.start(12345,new StartOrderRequest(adminDb.events.getFirst().eventId(),808L)).status()
                ==OrderStatus.IN_PROGRESS,"Fallback administrator can start via notification");
        optional.changeStatus(admin,12345,new StatusRequest(OrderStatus.CLOSED));
        check(adminDb.events.getLast().type()==EventType.ORDER_CLOSED&&adminDb.events.getLast().recipientTelegramId()==808L,"Admin closes; creator notified");
        // A staff user may create an order even before the permitted administrator's first login.
        optional.create(CREATOR,new CreateOrderRequest(12346,"12345678",PickupPoint.IZMAIL,"No executor",
                UploadMode.OTHER,1,null, OrderCategory.TEXTILE, ProductType.MENS_T_SHIRTS, "DTF shirt", PaymentStatus.UNPAID),List.of(upload));
        check(adminDb.events.getLast().recipientTelegramId()==808L,"Fallback recipient does not require an existing profile");
    }
    static class FakeRepo implements OrderRepositoryPort {
        final Map<Integer,OrderAggregate> rows=new LinkedHashMap<>();
        final List<OrderEvent> events=new ArrayList<>();
        public OrderAggregate create(OrderAggregate o,OrderEvent event){
            if(rows.putIfAbsent(o.order().orderId(),o)!=null)throw new OrderAlreadyExistsException("duplicate");
            events.add(event);return o;
        }
        public Optional<OrderAggregate> findById(int id){return Optional.ofNullable(rows.get(id));}
        public OrderPage list(OrderStatus status,int offset,int limit){
            var found=rows.values().stream().filter(x->status==null||status==x.order().status()).toList();
            return new OrderPage(found.stream().skip(offset).limit(limit).toList(),found.size());
        }
        public OrderAggregate update(OrderAggregate expected,Order replacement,OrderEvent event){
            return updateWithFiles(expected,replacement,expected.files(),event);
        }
        public OrderAggregate updateWithFiles(OrderAggregate expected,Order replacement,List<OrderFile> files,OrderEvent event){
            if(!expected.equals(rows.get(replacement.orderId())))throw new OrderConflictException("conflict");
            var updated=new OrderAggregate(replacement,files);rows.put(replacement.orderId(),updated);
            if(event!=null)events.add(event);return updated;
        }
        public void delete(OrderAggregate expected){
            if(!rows.remove(expected.order().orderId(),expected))throw new OrderConflictException("conflict");
        }
    }
    static class FakeStorage implements FileStoragePort {
        final Set<String> blobs=new HashSet<>();
        public StoredFile store(UUID id,UploadPart upload,long limit){
            check(upload.declaredBytes()<=limit,"limit");String path=id+".blob";blobs.add(path);return new StoredFile(path,upload.declaredBytes());
        }
        public InputStream open(String path,long expected){return new ByteArrayInputStream(new byte[(int)expected]);}
        public void delete(String path){blobs.remove(path);}
    }
    static class FakeOutbox implements OutboxRepositoryPort {
        final OrderEvent event;int retry;boolean delivered;
        FakeOutbox(OrderEvent event){this.event=event;}
        public Optional<OutboxClaim> claimNext(Instant now,Instant until){return delivered?Optional.empty():Optional.of(new OutboxClaim(event,UUID.randomUUID(),retry+1));}
        public void markDelivered(OutboxClaim claim,Instant now){delivered=true;}
        public void markFailed(OutboxClaim claim,String code,Instant now){throw new AssertionError("Unexpected permanent failure");}
        public void reschedule(OutboxClaim claim,String code,Instant next){retry++;}
    }
    private static void check(boolean ok,String description){if(!ok)throw new AssertionError(description);}
    private static void expect(Class<? extends RuntimeException> type,Runnable action){
        try{action.run();}catch(RuntimeException ex){if(type.isInstance(ex))return;throw new AssertionError("Unexpected exception",ex);}
        throw new AssertionError("Expected "+type.getName());
    }
}
