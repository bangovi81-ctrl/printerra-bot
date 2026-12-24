package com.dtf.bot.printerra.bot.message;

import com.dtf.bot.printerra.enums.BotState;
import java.util.Set;

/** Контракт обработчика группы состояний BotState. */
public interface MessageStateHandler {
    Set<BotState> states();

    void handle(MessageContext context);
}
