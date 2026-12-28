package com.dtf.bot.printerra.orders.api;
import com.dtf.bot.printerra.orders.dto.*;
public interface InternalOrdersApi { StartOrderResponse start(int orderId, StartOrderRequest request); }
