package com.dtf.bot.printerra.bot.callback;

import java.util.Set;

/** Контракт обработчика группы callbackData. */
public interface CallbackActionHandler {

    Set<String> actions();

    void handle(CallbackContext context);
}
