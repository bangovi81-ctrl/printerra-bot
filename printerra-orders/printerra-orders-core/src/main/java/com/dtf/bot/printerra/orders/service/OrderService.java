package com.dtf.bot.printerra.orders.service;

import com.dtf.bot.printerra.orders.api.OrdersApi;
import com.dtf.bot.printerra.orders.dto.*;
import com.dtf.bot.printerra.orders.enums.EventType;
import com.dtf.bot.printerra.orders.enums.OrderStatus;
import com.dtf.bot.printerra.orders.exception.*;
import com.dtf.bot.printerra.orders.mapper.OrderMapper;
import com.dtf.bot.printerra.orders.model.*;
import com.dtf.bot.printerra.orders.security.OrderAccessPolicy;
import com.dtf.bot.printerra.orders.spi.FileStoragePort;
import com.dtf.bot.printerra.orders.spi.OrderRepositoryPort;
import com.dtf.bot.printerra.orders.spi.RegistrationPort;
import com.dtf.bot.printerra.orders.validation.OrderValidator;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class OrderService implements OrdersApi {
    private static final int PAGE_SIZE = 10;
    private final OrderRepositoryPort repository;
    private final FileStoragePort storage;
    private final RegistrationPort registration;
    private final OrderAccessPolicy policy;
    private final OrderValidator validator;
    private final OrderMapper mapper;
    private final Clock clock;
    public OrderService(OrderRepositoryPort repository, FileStoragePort storage, RegistrationPort registration,
                        OrderAccessPolicy policy,
                        OrderValidator validator, OrderMapper mapper, Clock clock) {
        this.repository = repository; this.storage = storage; this.registration = registration;
        this.policy = policy; this.validator = validator;
        this.mapper = mapper; this.clock = clock;
    }
    @Override
    public OrderResponse create(Actor actor, CreateOrderRequest request, List<UploadPart> parts) {
        policy.requireEmployee(actor);
        var details = validator.validateCreateDetails(request, parts);
        int orderId = request.orderId();
        if (repository.findById(orderId).isPresent()) throw new OrderAlreadyExistsException("Заказ уже существует");
        Long executorId = registration.getDefaultExecutorId();
        // Registration selected an authorized EXECUTOR/ADMIN from its current snapshot.
        // An allowed ADMIN may not have logged in yet; this must not prevent order creation.
        // Actual actions on the order still require an active authenticated actor.
        if (executorId == null || executorId <= 0)
            throw new RegistrationUnavailableException("Не удалось определить получателя нового заказа");
        List<OrderFile> files = new ArrayList<>();
        long total = 0;
        // Complete file writes before inserting DB records. Cleanup known failures only.
        try {
            for (int i = 0; i < parts.size(); i++) {
                UploadPart part = parts.get(i);
                UUID fileId = UUID.randomUUID();
                long limit = Math.min(validator.maxFileBytes(), validator.maxTotalBytes() - total);
                StoredFile stored = storage.store(fileId, part, limit);
                files.add(new OrderFile(fileId, orderId, i, stored.path(),
                        validator.safeOriginalName(part.originalName()), stored.sizeBytes(), details.get(i).printSize(),
                        details.get(i).mugPosition(), details.get(i).comment()));
                total += stored.sizeBytes();
            }
        } catch (RuntimeException ex) {
            cleanup(files);
            throw ex;
        }
        UUID eventId = UUID.randomUUID();
        var now = clock.instant();
        Order order = new Order(orderId, eventId, actor.userId(), actor.telegramId(), executorId,
                validator.normalizePhone(request.phone()), request.pickupPoint(),
                validator.normalizeDescription(request.description()), OrderStatus.OPEN, request.uploadMode(),
                files.size(), 0, false, now, now,
                request.category(), request.productType(), validator.normalizeProductName(request.productName()), request.paymentStatus());
        try {
            return mapper.toResponse(repository.create(new OrderAggregate(order, files),
                    new OrderEvent(eventId, orderId, EventType.ORDER_CREATED, executorId)));
        } catch (OrderAlreadyExistsException ex) {
            cleanup(files);
            throw ex;
        }
        // On unknown commit/network failure retain files rather than delete potentially committed data.
    }
    @Override public OrderResponse get(Actor actor, int id) {
        policy.requireEmployee(actor); return mapper.toResponse(find(id));
    }
    @Override public OrderPageResponse list(Actor actor, OrderStatus status, int page) {
        policy.requireEmployee(actor);
        if (page < 0 || page > 100000) throw new InvalidOrderException("Некорректная страница");
        var result = repository.list(status, page * PAGE_SIZE, PAGE_SIZE);
        long totalPages = (result.total() + PAGE_SIZE - 1) / PAGE_SIZE;
        return new OrderPageResponse(result.orders().stream().map(mapper::toResponse).toList(),
                page, PAGE_SIZE, result.total(), totalPages, page > 0, (long) page + 1 < totalPages);
    }
    @Override public OrderResponse edit(Actor actor, int id, EditOrderRequest request) {
        var original = find(id); var o = original.order(); policy.requireEditor(actor, o);
        if (request == null || (request.phone() == null && request.pickupPoint() == null && request.description() == null
                && request.category() == null && request.productType() == null && request.productName() == null && request.paymentStatus() == null && request.sizes() == null))
            throw new InvalidOrderException("Укажите поле для редактирования");
        var category = request.category() == null ? o.category() : request.category();
        var productType = request.productType() == null ? o.productType() : request.productType();
        var productName = request.productName() == null ? o.productName() : request.productName();
        var paymentStatus = request.paymentStatus() == null ? o.paymentStatus() : request.paymentStatus();
        if (request.category() != null || request.productType() != null || request.productName() != null) {
            validator.validateProduct(category, productType, productName);
            productName = validator.normalizeProductName(productName);
        }
        if (request.paymentStatus() != null) validator.validatePayment(paymentStatus);
        Order updated = new Order(o.orderId(), o.creationEventId(), o.creatorUserId(), o.creatorTelegramId(),
                o.executorTelegramId(), request.phone() == null ? o.phone() : validator.normalizePhone(request.phone()),
                request.pickupPoint() == null ? o.pickupPoint() : request.pickupPoint(),
                request.description() == null ? o.description() : validator.normalizeDescription(request.description()),
                o.status(), o.uploadMode(), o.fileCount(), o.version()+1, o.callbackStarted(), o.createdAt(), clock.instant(),
                category, productType, productName, paymentStatus);
        // A category change must not leave incompatible print instructions behind.
        if (request.sizes() == null) {
            if (OrderValidator.printRulesChanged(o.category(), o.productType(), category, productType))
                throw new InvalidOrderException("Укажите параметры файлов для новой категории");
            return mapper.toResponse(repository.update(original, updated, null));
        }
        var details = validator.validateFileDetails(category, productType, o.uploadMode(), original.files().size(), request.sizes());
        List<OrderFile> replacementFiles = new ArrayList<>();
        for (int i = 0; i < original.files().size(); i++) {
            var f = original.files().get(i);
            var d = details.get(i);
            replacementFiles.add(new OrderFile(f.fileId(), f.orderId(), f.fileIndex(), f.storagePath(),
                    f.originalName(), f.sizeBytes(), d.printSize(), d.mugPosition(), d.comment()));
        }
        return mapper.toResponse(repository.updateWithFiles(original, updated, replacementFiles, null));
    }
    @Override public OrderResponse changeStatus(Actor actor, int id, StatusRequest request) {
        var original = find(id); var o = original.order(); policy.requireExecutor(actor, o);
        if (request == null || request.status() == null) throw new InvalidOrderException("Укажите статус");
        if (o.status() == request.status()) return mapper.toResponse(original);
        var event = request.status() == OrderStatus.CLOSED
                ? new OrderEvent(UUID.randomUUID(), id, EventType.ORDER_CLOSED, o.creatorTelegramId()) : null;
        return mapper.toResponse(repository.update(original, change(o, request.status(), o.callbackStarted(), clock), event));
    }
    @Override public void delete(Actor actor, int id) {
        var original = find(id); policy.requireEditor(actor, original.order());
        repository.delete(original); // DB, then file cleanup. Failed cleanup leaves an orphan, not a broken order.
        cleanup(original.files());
    }
    @Override public DownloadFile download(Actor actor, int id, UUID fileId) {
        policy.requireEmployee(actor);
        var f = find(id).files().stream().filter(x -> x.fileId().equals(fileId)).findFirst()
                .orElseThrow(() -> new FileNotFoundException("Файл не найден"));
        return new DownloadFile(f.originalName(), f.sizeBytes(), storage.open(f.storagePath(), f.sizeBytes()));
    }
    private OrderAggregate find(int id) {
        validator.validateId(id);
        return repository.findById(id).orElseThrow(() -> new OrderNotFoundException("Заказ не найден"));
    }
    private void cleanup(List<OrderFile> files) {
        for (var file : files) {
            try { storage.delete(file.storagePath()); }
            catch (RuntimeException ignored) { System.getLogger(OrderService.class.getName()).log(System.Logger.Level.WARNING, "Orphan file cleanup failed: " + file.fileId()); }
        }
    }
    static Order change(Order o, OrderStatus status, boolean callbackStarted, Clock clock) {
        return new Order(o.orderId(), o.creationEventId(), o.creatorUserId(), o.creatorTelegramId(),
                o.executorTelegramId(), o.phone(), o.pickupPoint(), o.description(), status, o.uploadMode(),
                o.fileCount(), o.version()+1, callbackStarted, o.createdAt(), clock.instant(),
                o.category(), o.productType(), o.productName(), o.paymentStatus());
    }
}
