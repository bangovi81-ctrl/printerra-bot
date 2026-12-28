package com.dtf.bot.printerra.notifications.api;

import com.dtf.bot.printerra.notifications.dto.CallbackResult;
import com.dtf.bot.printerra.notifications.model.CallbackAction;

public interface OrderCallbackApi {
    CallbackResult handle(CallbackAction action);
}
