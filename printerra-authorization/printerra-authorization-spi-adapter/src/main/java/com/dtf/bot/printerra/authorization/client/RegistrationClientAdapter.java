package com.dtf.bot.printerra.authorization.client;

import com.dtf.bot.printerra.authorization.exception.AccessDeniedException;
import com.dtf.bot.printerra.authorization.exception.RegistrationUnavailableException;
import com.dtf.bot.printerra.authorization.model.TelegramUser;
import com.dtf.bot.printerra.authorization.model.UserProfile;
import com.dtf.bot.printerra.authorization.spi.RegistrationPort;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import java.util.Objects;
import java.util.function.Supplier;

public class RegistrationClientAdapter implements RegistrationPort {
    private final RestClient client;

    public RegistrationClientAdapter(RestClient client) {
        this.client = Objects.requireNonNull(client);
    }

    @Override
    public UserProfile registerOrGet(TelegramUser telegramUser) {
        return call(() -> client.post()
                .uri("/internal/users/register")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(telegramUser)
                .retrieve().body(UserProfile.class), false);
    }

    @Override
    public UserProfile getUserByTelegramId(Long telegramId) {
        return call(() -> client.get()
                .uri("/internal/users/telegram/{telegramId}", telegramId)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve().body(UserProfile.class), true);
    }

    private static UserProfile call(Supplier<UserProfile> request, boolean lookup) {
        try {
            UserProfile profile = request.get();
            if (profile == null) throw unavailable();
            return profile;
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            if (status == 403 || (lookup && status == 404)) {
                throw new AccessDeniedException("Пользователь не имеет доступа");
            }
            // 401 here means invalid service credentials, not a failed user login.
            // Do not expose upstream response bodies, URLs or credentials.
            throw unavailable();
        } catch (RestClientException ex) {
            throw unavailable();
        }
    }

    private static RegistrationUnavailableException unavailable() {
        return new RegistrationUnavailableException("Сервис регистрации недоступен");
    }
}
