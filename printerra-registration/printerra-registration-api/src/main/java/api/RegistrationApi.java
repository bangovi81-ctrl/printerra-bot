package api;

import dto.RegistrationRequest;
import dto.RegistrationResponse;

public interface RegistrationApi {
    RegistrationResponse registerOrGet(RegistrationRequest request);

    RegistrationResponse getUserByTelegramId(Long telegramId);

    boolean isUserAllowed(Long telegramId);

    /** Effective allowed recipient for new orders: configured active executor, otherwise ADMIN. */
    Long getDefaultExecutorId();
}
