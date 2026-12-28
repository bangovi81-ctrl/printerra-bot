package com.dtf.bot.printerra.authorization.service;

import com.dtf.bot.printerra.authorization.api.AuthorizationApi;
import com.dtf.bot.printerra.authorization.dto.LoginResponse;
import com.dtf.bot.printerra.authorization.dto.TelegramLoginRequest;
import com.dtf.bot.printerra.authorization.exception.AccessDeniedException;
import com.dtf.bot.printerra.authorization.exception.InvalidAccessTokenException;
import com.dtf.bot.printerra.authorization.exception.InvalidRequestException;
import com.dtf.bot.printerra.authorization.exception.RegistrationUnavailableException;
import com.dtf.bot.printerra.authorization.model.TelegramUser;
import com.dtf.bot.printerra.authorization.model.TokenIdentity;
import com.dtf.bot.printerra.authorization.model.UserProfile;
import com.dtf.bot.printerra.authorization.spi.AccessTokenPort;
import com.dtf.bot.printerra.authorization.spi.RegistrationPort;
import com.dtf.bot.printerra.authorization.spi.TelegramInitDataPort;

import java.util.Objects;

public class AuthorizationService implements AuthorizationApi {
    private final TelegramInitDataPort telegramPort;
    private final RegistrationPort registrationPort;
    private final AccessTokenPort tokenPort;

    public AuthorizationService(TelegramInitDataPort telegramPort,
                                RegistrationPort registrationPort,
                                AccessTokenPort tokenPort) {
        this.telegramPort = Objects.requireNonNull(telegramPort);
        this.registrationPort = Objects.requireNonNull(registrationPort);
        this.tokenPort = Objects.requireNonNull(tokenPort);
    }

    @Override
    public LoginResponse login(TelegramLoginRequest request) {
        if (request == null || request.initData() == null || request.initData().isBlank()) {
            throw new InvalidRequestException("Передайте Telegram initData");
        }
        // Never take an ID or role directly from the frontend.
        TelegramUser telegramUser = telegramPort.verify(request.initData());
        UserProfile user = registrationPort.registerOrGet(telegramUser);
        validateProfile(user, telegramUser.telegramId());
        var issued = tokenPort.issue(new TokenIdentity(user.userId(), user.telegramId(), user.role()));
        return new LoginResponse(issued.value(), "Bearer", issued.expiresInSeconds(), user);
    }

    @Override
    public UserProfile me(String accessToken) {
        TokenIdentity identity = tokenPort.verify(accessToken);
        UserProfile user = registrationPort.getUserByTelegramId(identity.telegramId());
        validateProfile(user, identity.telegramId());
        if (!identity.userId().equals(user.userId()) || identity.role() != user.role()) {
            throw new InvalidAccessTokenException("Права доступа изменились. Войдите снова.");
        }
        return user;
    }

    private static void validateProfile(UserProfile user, Long expectedId) {
        if (user == null || user.userId() == null || user.role() == null
                || user.telegramId() == null || !user.telegramId().equals(expectedId)
                || user.firstName() == null || user.firstName().isBlank()) {
            throw new RegistrationUnavailableException("Некорректный ответ Registration");
        }
        if (!user.active()) {
            throw new AccessDeniedException("Пользователь неактивен");
        }
    }
}
