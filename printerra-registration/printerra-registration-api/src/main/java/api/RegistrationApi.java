package api;

import dto.RegistrationRequest;
import dto.RegistrationResponse;

public interface RegistrationApi {

    RegistrationResponse registerOrGet(
            RegistrationRequest request
    );

    RegistrationResponse getUserByTelegramId(
            Long telegramId
    );

    boolean isUserAllowed(Long telegramId);

    Long getDefaultExecutorId();
}
