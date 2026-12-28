package policy;

import enums.UserRole;
import exception.UserNotAllowedException;

import java.util.Objects;
import java.util.Set;

public class RegistrationAccessPolicy {
    private final Set<Long> allowedUserIds;
    private final Long executorUserId;

    public RegistrationAccessPolicy(Set<Long> allowedUserIds, Long executorUserId) {
        if (allowedUserIds == null || allowedUserIds.isEmpty()
                || allowedUserIds.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException("allowed-user-ids must contain positive Telegram IDs");
        }
        if (executorUserId == null || executorUserId <= 0
                || !allowedUserIds.contains(executorUserId)) {
            throw new IllegalArgumentException("executor-user-id must belong to allowed-user-ids");
        }
        this.allowedUserIds = Set.copyOf(allowedUserIds);
        this.executorUserId = executorUserId;
    }

    public boolean isAllowed(Long telegramId) {
        return telegramId != null && telegramId > 0 && allowedUserIds.contains(telegramId);
    }

    public UserRole resolveRole(Long telegramId) {
        if (!isAllowed(telegramId)) {
            throw new UserNotAllowedException("Доступ запрещён");
        }
        return Objects.equals(telegramId, executorUserId)
                ? UserRole.EXECUTOR : UserRole.USER;
    }

    public Long getExecutorUserId() {
        return executorUserId;
    }
}
