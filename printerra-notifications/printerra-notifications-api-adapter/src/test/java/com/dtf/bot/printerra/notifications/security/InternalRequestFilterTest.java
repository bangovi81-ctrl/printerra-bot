package com.dtf.bot.printerra.notifications.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;

class InternalRequestFilterTest {
    private final String secret = "t".repeat(32);

    @Test
    void onlyCorrectSecretPasses() throws Exception {
        assertEquals(200, invoke("Bearer " + secret));
        assertEquals(401, invoke("Bearer " + "f".repeat(32)));
        assertEquals(401, invoke(null));
        assertThrows(IllegalArgumentException.class, () -> new InternalRequestFilter("weak"));
    }

    private int invoke(String header) throws Exception {
        var filter = new InternalRequestFilter(secret);
        var request = new MockHttpServletRequest("POST", "/internal/notifications/events");
        if (header != null) request.addHeader("Authorization", header);
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response.getStatus();
    }
}
