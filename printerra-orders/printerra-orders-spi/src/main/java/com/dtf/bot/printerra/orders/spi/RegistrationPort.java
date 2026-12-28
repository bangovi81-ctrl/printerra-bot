package com.dtf.bot.printerra.orders.spi;
import com.dtf.bot.printerra.orders.model.RegisteredUser;
public interface RegistrationPort {
    RegisteredUser getUserByTelegramId(long telegramId);
    Long getDefaultExecutorId();
}
