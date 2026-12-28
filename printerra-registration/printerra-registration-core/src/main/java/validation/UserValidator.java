package validation;

import dto.RegistrationRequest;
import exception.InvalidUserException;

public class UserValidator {
    private static final int MAX_PROFILE_FIELD_LENGTH = 255;

    public void validate(RegistrationRequest request) {
        if (request == null) {
            throw new InvalidUserException("Данные пользователя обязательны");
        }
        validateTelegramId(request.telegramId());
        validateField(request.firstName(), "firstName", true);
        validateField(request.lastName(), "lastName", false);
        validateField(request.username(), "username", false);
    }

    public void validateTelegramId(Long telegramId) {
        if (telegramId == null || telegramId <= 0) {
            throw new InvalidUserException("Telegram ID должен быть положительным числом");
        }
    }

    private void validateField(String value, String field, boolean required) {
        if (required && (value == null || value.isBlank())) {
            throw new InvalidUserException(field + " не может быть пустым");
        }
        if (value != null && (value.codePointCount(0, value.length()) > MAX_PROFILE_FIELD_LENGTH
                || value.indexOf('\0') >= 0)) {
            throw new InvalidUserException("Недопустимое значение " + field);
        }
    }
}
