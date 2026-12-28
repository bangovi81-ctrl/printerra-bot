package com.dtf.bot.printerra.authorization.spi;

import com.dtf.bot.printerra.authorization.model.TelegramUser;
import com.dtf.bot.printerra.authorization.model.UserProfile;

public interface RegistrationPort {
    UserProfile registerOrGet(TelegramUser telegramUser);

    UserProfile getUserByTelegramId(Long telegramId);
}
