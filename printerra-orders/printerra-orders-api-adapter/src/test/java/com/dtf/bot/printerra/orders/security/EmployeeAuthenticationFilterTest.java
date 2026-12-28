package com.dtf.bot.printerra.orders.security;
import com.dtf.bot.printerra.orders.exception.InvalidTokenException;
import com.dtf.bot.printerra.orders.model.Actor;
import com.dtf.bot.printerra.orders.enums.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
class EmployeeAuthenticationFilterTest {
    @Test void rejectsUnauthenticatedAndSetsVerifiedActor()throws Exception{
        Actor actor=new Actor(UUID.randomUUID(),101L,UserRole.USER);
        var filter=new EmployeeAuthenticationFilter(header->{
            if(!"Bearer valid".equals(header))throw new InvalidTokenException("bad");return actor;
        });
        var bad=new MockHttpServletRequest("POST","/api/v1/orders");
        var badResponse=new MockHttpServletResponse();
        filter.doFilter(bad,badResponse,new MockFilterChain());
        assertEquals(401,badResponse.getStatus());
        var good=new MockHttpServletRequest("POST","/api/v1/orders");good.addHeader("Authorization","Bearer valid");
        var goodResponse=new MockHttpServletResponse();
        filter.doFilter(good,goodResponse,new MockFilterChain());
        assertEquals(actor,good.getAttribute("authenticatedActor"));
        assertEquals(200,goodResponse.getStatus());
    }
    @Test void restrictsInternalServiceTokenToStart()throws Exception{
        var filter=new InternalRequestFilter("x".repeat(32));
        var request=new MockHttpServletRequest("POST","/internal/orders/12345/start");
        request.setServletPath("/internal/orders/12345/start");
        request.addHeader("Authorization","Bearer "+"x".repeat(32));
        var response=new MockHttpServletResponse();filter.doFilter(request,response,new MockFilterChain());
        assertEquals(200,response.getStatus());
        var wrong=new MockHttpServletRequest("GET","/internal/orders/12345/start");
        wrong.setServletPath("/internal/orders/12345/start");wrong.addHeader("Authorization","Bearer "+"x".repeat(32));
        var denied=new MockHttpServletResponse();filter.doFilter(wrong,denied,new MockFilterChain());
        assertEquals(403,denied.getStatus());
    }
}
