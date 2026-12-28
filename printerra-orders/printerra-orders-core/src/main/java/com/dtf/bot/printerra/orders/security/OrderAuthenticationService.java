package com.dtf.bot.printerra.orders.security;
import com.dtf.bot.printerra.orders.api.OrderAuthenticationApi;
import com.dtf.bot.printerra.orders.exception.*;
import com.dtf.bot.printerra.orders.model.*;
import com.dtf.bot.printerra.orders.spi.*;
public class OrderAuthenticationService implements OrderAuthenticationApi {
    private final TokenVerifierPort tokens;
    private final RegistrationPort registration;
    public OrderAuthenticationService(TokenVerifierPort tokens, RegistrationPort registration) {
        this.tokens = tokens; this.registration = registration;
    }
    @Override
    public Actor authenticate(String header) {
        if (header == null || header.length() > 4103 || header.length() <= 7
                || !header.regionMatches(true, 0, "Bearer ", 0, 7))
            throw new InvalidTokenException("Требуется Bearer JWT");
        Actor identity = tokens.verify(header.substring(7));
        Actor current = activeActor(identity.telegramId());
        if (!current.equals(identity)) throw new InvalidTokenException("Права изменились. Войдите снова.");
        return current;
    }
    public Actor activeActor(long telegramId) {
        RegisteredUser user = registration.getUserByTelegramId(telegramId);
        if (user == null || user.userId() == null || user.role() == null
                || user.telegramId() == null || user.telegramId() != telegramId)
            throw new RegistrationUnavailableException("Некорректный ответ Registration");
        if (!user.active()) throw new AccessDeniedException("Пользователь неактивен");
        return new Actor(user.userId(), user.telegramId(), user.role());
    }
}
