package dto;

public record RegistrationRequest(
        Long telegramId,
        String firstName,
        String lastName,
        String username
) {
}