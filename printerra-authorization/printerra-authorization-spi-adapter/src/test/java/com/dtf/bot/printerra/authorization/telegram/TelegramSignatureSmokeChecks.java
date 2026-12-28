package com.dtf.bot.printerra.authorization.telegram;

import com.dtf.bot.printerra.authorization.exception.InvalidInitDataException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

public class TelegramSignatureSmokeChecks {
    static final String BOT_TOKEN = "123456:DEMO_NOT_A_REAL_BOT_TOKEN";
    // Generated offline with Python hmac and urllib, independent of Java implementation.
    static final String FIXTURE = "auth_date=1760000000&query_id=DEMO%2BID&user=%7B%22id%22%3A123456789%2C%22first_name%22%3A%22Alex+%2B+%D0%98%22%2C%22username%22%3A%22demo%22%7D&signature=DEMO-SIGNATURE&hash=3b726592b5c6acbba69cc1bf612d150d52bf0619ffc84b3cee1db7ad1120e9c4";
    static final Instant AUTH_DATE = Instant.ofEpochSecond(1760000000L);

    public static void main(String[] args) {
        runAll();
        System.out.println("Telegram HMAC smoke checks passed");
    }

    public static void runAll() {
        var validator = validatorAt(AUTH_DATE.plusSeconds(30), BOT_TOKEN);
        String user = validator.verifyAndGetUserJson(FIXTURE);
        if (!user.equals("{\"id\":123456789,\"first_name\":\"Alex + И\",\"username\":\"demo\"}")) {
            throw new AssertionError("Signed profile contents changed");
        }
        // The order of query fields may change, but their sorted canonical form is stable.
        String[] split = FIXTURE.split("&");
        java.util.Collections.reverse(java.util.Arrays.asList(split));
        validator.verifyAndGetUserJson(String.join("&", split));

        rejects(() -> validator.verifyAndGetUserJson(FIXTURE.replace("123456789", "987654321")));
        rejects(() -> validator.verifyAndGetUserJson(FIXTURE + "&auth_date=1760000000"));
        rejects(() -> validator.verifyAndGetUserJson(FIXTURE + "&%zz=bad"));
        rejects(() -> validator.verifyAndGetUserJson(FIXTURE + "&unexpected=extra"));
        rejects(() -> validatorAt(AUTH_DATE.plusSeconds(301), BOT_TOKEN).verifyAndGetUserJson(FIXTURE));
        rejects(() -> validatorAt(AUTH_DATE.minusSeconds(31), BOT_TOKEN).verifyAndGetUserJson(FIXTURE));
        rejects(() -> validatorAt(AUTH_DATE, "123456:WRONG_BUT_VALID_FORMAT_TOKEN").verifyAndGetUserJson(FIXTURE));
        rejects(() -> validator.verifyAndGetUserJson("x".repeat(16385)));
        rejects(() -> validator.verifyAndGetUserJson("auth_date=1760000000"));
    }

    static TelegramSignatureValidator validatorAt(Instant time, String token) {
        return new TelegramSignatureValidator(token, Duration.ofMinutes(5), Clock.fixed(time, ZoneOffset.UTC));
    }

    private static void rejects(Runnable call) {
        try { call.run(); }
        catch (InvalidInitDataException expected) { return; }
        throw new AssertionError("Invalid initData accepted");
    }
}
