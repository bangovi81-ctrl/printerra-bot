package com.dtf.bot.printerra.authorization.telegram;

import com.dtf.bot.printerra.authorization.exception.InvalidInitDataException;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Telegram Mini App HMAC validation (not the Telegram Login Widget algorithm). */
public final class TelegramSignatureValidator {
    public static final int MAX_INIT_DATA_LENGTH = 16384;
    private static final Duration FUTURE_TOLERANCE = Duration.ofSeconds(30);
    private final byte[] secretKey;
    private final Duration maxAge;
    private final Clock clock;

    public TelegramSignatureValidator(String botToken, Duration maxAge, Clock clock) {
        if (botToken == null || !botToken.matches("[0-9]{1,20}:[A-Za-z0-9_-]{20,}")) {
            throw new IllegalArgumentException("Telegram bot token is required");
        }
        if (maxAge == null || maxAge.compareTo(Duration.ofSeconds(1)) < 0
                || maxAge.compareTo(Duration.ofMinutes(10)) > 0) {
            throw new IllegalArgumentException("initData max age must be between 1 and 600 seconds");
        }
        this.secretKey = hmac("WebAppData".getBytes(StandardCharsets.UTF_8), botToken);
        this.maxAge = maxAge;
        this.clock = Objects.requireNonNull(clock);
    }

    public String verifyAndGetUserJson(String initData) {
        if (initData == null || initData.isBlank() || initData.length() > MAX_INIT_DATA_LENGTH) {
            throw invalid();
        }
        Map<String, String> fields = parse(initData);
        String hash = fields.remove("hash");
        if (hash == null || !hash.matches("[0-9a-fA-F]{64}")) throw invalid();

        // HMAC verification: include every received field except hash, including
        // signature if Telegram sent it. Do not reserialize the user JSON.
        String dataCheckString = fields.entrySet().stream()
                .map(e -> e.getKey() + "=" + e.getValue())
                .collect(Collectors.joining("\n"));

        if (!MessageDigest.isEqual(hmac(secretKey, dataCheckString), HexFormat.of().parseHex(hash))) {
            throw invalid();
        }

        String authDate = fields.get("auth_date");
        if (authDate == null || !authDate.matches("[0-9]{1,12}")) throw invalid();
        try {
            Instant now = clock.instant();
            long seconds = Long.parseLong(authDate);
            if (seconds <= 0) throw invalid();
            Instant issued = Instant.ofEpochSecond(seconds);
            if (issued.isBefore(now.minus(maxAge)) || issued.isAfter(now.plus(FUTURE_TOLERANCE))) {
                throw invalid();
            }
        } catch (DateTimeException | NumberFormatException ex) {
            throw invalid();
        }

        String user = fields.get("user");
        if (user == null || user.isBlank()) throw invalid();
        return user;
    }

    private static Map<String, String> parse(String initData) {
        var result = new TreeMap<String, String>();
        String[] pairs = initData.split("&", -1);
        if (pairs.length > 64) throw invalid();
        for (String pair : pairs) {
            int sep = pair.indexOf('=');
            if (sep < 1) throw invalid();
            try {
                String key = URLDecoder.decode(pair.substring(0, sep), StandardCharsets.UTF_8);
                String value = URLDecoder.decode(pair.substring(sep + 1), StandardCharsets.UTF_8);
                if (!key.matches("[A-Za-z0-9_]+") || value.indexOf('\n') >= 0
                        || value.indexOf('\r') >= 0 || value.indexOf('\0') >= 0
                        || result.putIfAbsent(key, value) != null) {
                    throw invalid();
                }
            } catch (IllegalArgumentException ex) {
                throw invalid();
            }
        }
        return result;
    }

    private static byte[] hmac(byte[] key, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("HMAC unavailable", ex);
        }
    }

    private static InvalidInitDataException invalid() {
        return new InvalidInitDataException("Недействительные или устаревшие данные Telegram");
    }
}
