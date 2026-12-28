package com.dtf.bot.printerra.authorization.client;

import com.dtf.bot.printerra.authorization.enums.UserRole;
import com.dtf.bot.printerra.authorization.exception.AccessDeniedException;
import com.dtf.bot.printerra.authorization.exception.RegistrationUnavailableException;
import com.dtf.bot.printerra.authorization.model.TelegramUser;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class RegistrationClientAdapterTest {
    private static final String SECRET = "x".repeat(32);
    private static final String BASE = "http://registration:8081";

    @Test
    void registersViaExistingHttpContract() {
        var builder = builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(BASE + "/internal/users/register"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + SECRET))
                .andRespond(withSuccess("""
                    {"userId":"12345678-1234-1234-1234-123456789abc","telegramId":101,
                     "firstName":"Demo","lastName":null,"username":null,"role":"EXECUTOR","active":true}
                    """, MediaType.APPLICATION_JSON));
        var profile = new RegistrationClientAdapter(builder.build())
                .registerOrGet(new TelegramUser(101L, "Demo", null, null));
        assertEquals(101L, profile.telegramId());
        assertEquals(UserRole.EXECUTOR, profile.role());
        assertTrue(profile.active());
        server.verify();
    }

    @Test
    void registrationDeniedAndServiceCredentialErrorAreDifferent() {
        var builder = builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(BASE + "/internal/users/register"))
                .andRespond(withStatus(HttpStatus.FORBIDDEN));
        server.expect(requestTo(BASE + "/internal/users/telegram/101"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));
        var adapter = new RegistrationClientAdapter(builder.build());
        assertThrows(AccessDeniedException.class,
                () -> adapter.registerOrGet(new TelegramUser(101L, "Demo", null, null)));
        assertThrows(RegistrationUnavailableException.class, () -> adapter.getUserByTelegramId(101L));
        server.verify();
    }

    private RestClient.Builder builder() {
        return RestClient.builder().baseUrl(BASE).defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + SECRET);
    }
}
