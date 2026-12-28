package com.dtf.bot.printerra.authorization.service;

import org.junit.jupiter.api.Test;

class AuthorizationServiceTest {
    @Test
    void verifiesLoginAndAccessScenarios() {
        AuthorizationSmokeChecks.runAll();
    }
}
