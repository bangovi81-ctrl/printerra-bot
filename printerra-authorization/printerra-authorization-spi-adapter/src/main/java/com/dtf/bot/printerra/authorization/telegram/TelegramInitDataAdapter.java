package com.dtf.bot.printerra.authorization.telegram;

import com.dtf.bot.printerra.authorization.exception.InvalidInitDataException;
import com.dtf.bot.printerra.authorization.model.TelegramUser;
import com.dtf.bot.printerra.authorization.spi.TelegramInitDataPort;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.json.JsonMapper;
import java.util.Map;

public class TelegramInitDataAdapter implements TelegramInitDataPort {
    private final TelegramSignatureValidator signatureValidator;
    private final JsonMapper mapper = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .build();

    public TelegramInitDataAdapter(TelegramSignatureValidator signatureValidator) {
        this.signatureValidator = signatureValidator;
    }

    @Override
    public TelegramUser verify(String initData) {
        String signedJson = signatureValidator.verifyAndGetUserJson(initData);
        Map<?, ?> user;
        try {
            user = mapper.readValue(signedJson, Map.class);
        } catch (RuntimeException ex) {
            throw invalidUser();
        }
        if (user == null || Boolean.TRUE.equals(user.get("is_bot"))) throw invalidUser();
        Object id = user.get("id");
        if (!(id instanceof Integer || id instanceof Long)) throw invalidUser();
        long telegramId = ((Number) id).longValue();
        if (telegramId <= 0) throw invalidUser();
        return new TelegramUser(telegramId, field(user, "first_name", true),
                field(user, "last_name", false), field(user, "username", false));
    }

    private static String field(Map<?, ?> user, String key, boolean required) {
        Object value = user.get(key);
        if (value == null && !required) return null;
        if (!(value instanceof String text) || (required && text.isBlank())
                || text.codePointCount(0, text.length()) > 255 || text.indexOf(0) >= 0) {
            throw invalidUser();
        }
        return text;
    }

    private static InvalidInitDataException invalidUser() {
        return new InvalidInitDataException("Некорректный профиль Telegram");
    }
}
