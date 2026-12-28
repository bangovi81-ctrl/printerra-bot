package com.dtf.bot.printerra.authorization.telegram;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TelegramInitDataAdapterTest {
    @Test
    void verifiesHmacAndFreshness() {
        TelegramSignatureSmokeChecks.runAll();
    }

    @Test
    void readsOnlyAuthenticatedTelegramProfile() {
        var adapter = new TelegramInitDataAdapter(TelegramSignatureSmokeChecks.validatorAt(
                TelegramSignatureSmokeChecks.AUTH_DATE.plusSeconds(30),
                TelegramSignatureSmokeChecks.BOT_TOKEN));
        var profile = adapter.verify(TelegramSignatureSmokeChecks.FIXTURE);
        assertEquals(123456789L, profile.telegramId());
        assertEquals("Alex + И", profile.firstName());
        assertEquals("demo", profile.username());
        assertNull(profile.lastName());
    }
}
