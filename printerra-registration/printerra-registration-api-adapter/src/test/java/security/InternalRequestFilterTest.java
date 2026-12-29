package security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InternalRequestFilterTest {
    private static final String AUTH = "a".repeat(32);
    private static final String ORDERS = "b".repeat(32);

    @Test
    void onlyAuthorizationCanRegister() throws Exception {
        assertEquals(200, invoke("POST", "/internal/users/register", AUTH));
        assertEquals(403, invoke("POST", "/internal/users/register", ORDERS));
    }

    @Test
    void bothServicesCanRead() throws Exception {
        assertEquals(200, invoke("GET", "/internal/users/executor", AUTH));
        assertEquals(200, invoke("GET", "/internal/users/telegram/101/allowed", ORDERS));
    }

    @Test
    void missingOrWrongTokenRejected() throws Exception {
        assertEquals(401, invoke("GET", "/internal/users/executor", null));
        assertEquals(401, invoke("GET", "/internal/users/executor", "wrong"));
        assertEquals(403, invoke("DELETE", "/internal/users/telegram/101", AUTH));
    }

    @Test
    void onlyAuthorizationServiceCanReachAdminRoutes() throws Exception {
        assertEquals(200, invoke("GET", "/internal/admin/users", AUTH));
        assertEquals(403, invoke("GET", "/internal/admin/users", ORDERS));
        assertEquals(200, invoke("POST", "/internal/admin/users", AUTH));
        assertEquals(403, invoke("POST", "/internal/admin/users", ORDERS));
        assertEquals(200, invoke("PATCH", "/internal/admin/users/101", AUTH));
        assertEquals(403, invoke("DELETE", "/internal/admin/users/101", ORDERS));
        assertEquals(200, invoke("PUT", "/internal/admin/default-executor", AUTH));
        assertEquals(403, invoke("PUT", "/internal/admin/default-executor", ORDERS));
        assertEquals(403, invoke("GET", "/internal/admin/secret", AUTH));
        assertEquals(403, invoke("PATCH", "/internal/admin/users/101/extra", AUTH));
    }

    @Test
    void configurationMustHaveDistinctStrongTokens() {
        assertThrows(IllegalArgumentException.class, () -> new InternalRequestFilter(AUTH, AUTH));
        assertThrows(IllegalArgumentException.class, () -> new InternalRequestFilter("weak", ORDERS));
    }

    private int invoke(String method, String path, String token) throws Exception {
        var filter = new InternalRequestFilter(AUTH, ORDERS);
        var request = new MockHttpServletRequest(method, path);
        request.setServletPath(path);
        if (token != null) request.addHeader("Authorization", "Bearer " + token);
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response.getStatus();
    }
}
