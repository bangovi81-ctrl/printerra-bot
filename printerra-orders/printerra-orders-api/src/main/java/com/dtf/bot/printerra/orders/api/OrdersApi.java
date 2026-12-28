package com.dtf.bot.printerra.orders.api;
import com.dtf.bot.printerra.orders.dto.*;
import com.dtf.bot.printerra.orders.enums.OrderStatus;
import com.dtf.bot.printerra.orders.model.*;
import java.util.List;
import java.util.UUID;
public interface OrdersApi {
    OrderResponse create(Actor actor, CreateOrderRequest request, List<UploadPart> files);
    OrderResponse get(Actor actor, int orderId);
    OrderPageResponse list(Actor actor, OrderStatus status, int page);
    OrderResponse edit(Actor actor, int orderId, EditOrderRequest request);
    OrderResponse changeStatus(Actor actor, int orderId, StatusRequest request);
    void delete(Actor actor, int orderId);
    DownloadFile download(Actor actor, int orderId, UUID fileId);
}
