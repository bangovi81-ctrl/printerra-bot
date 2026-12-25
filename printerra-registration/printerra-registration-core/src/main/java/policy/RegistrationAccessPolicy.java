package policy;

import enums.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class RegistrationAccessPolicy {

    private final Set<Long> allowedUserIds;

    private final Long executorUserId;

    public boolean isAllowed(Long telegramId) {

        return telegramId != null
                && allowedUserIds.contains(telegramId);
    }

    public UserRole resolveRole(Long telegramId) {

        return Objects.equals(telegramId, executorUserId)
                ? UserRole.EXECUTOR
                : UserRole.USER;
    }
}