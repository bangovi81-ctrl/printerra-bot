package com.dtf.bot.printerra.authorization.spi;

import com.dtf.bot.printerra.authorization.model.TelegramUser;

public interface TelegramInitDataPort {
    TelegramUser verify(String initData);
}
