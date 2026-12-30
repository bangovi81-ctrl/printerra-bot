package com.dtf.bot.printerra.orders.security;
import com.dtf.bot.printerra.orders.api.OrderAuthenticationApi;
import com.dtf.bot.printerra.orders.exception.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.jspecify.annotations.NonNull;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

public final class EmployeeAuthenticationFilter extends OncePerRequestFilter {
    private final OrderAuthenticationApi authentication;
    public EmployeeAuthenticationFilter(OrderAuthenticationApi authentication){this.authentication=authentication;}
    @Override protected boolean shouldNotFilter(HttpServletRequest request) {
        // Only this exact capability endpoint is public. No CRUD or ticket issuance bypass.
        String path = request.getRequestURI().substring(request.getContextPath().length());
        String method = request.getMethod();
        return ("GET".equals(method) || "HEAD".equals(method) || "OPTIONS".equals(method))
                && path.matches("/api/v1/orders/downloads/[A-Za-z0-9_-]{43}");
    }
    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                              @NonNull FilterChain chain)throws ServletException,IOException{
        try{
            request.setAttribute("authenticatedActor",authentication.authenticate(request.getHeader("Authorization")));
        }catch(InvalidTokenException ex){reject(response,401,"INVALID_ACCESS_TOKEN");return;}
        catch(AccessDeniedException ex){reject(response,403,"ACCESS_DENIED");return;}
        catch(RegistrationUnavailableException ex){reject(response,503,"REGISTRATION_UNAVAILABLE");return;}
        chain.doFilter(request,response);
    }
    private void reject(HttpServletResponse response,int status,String code)throws IOException{
        response.setStatus(status);response.setCharacterEncoding("UTF-8");response.setContentType("application/json");
        response.setHeader("Cache-Control","no-store");
        if(status==401)response.setHeader("WWW-Authenticate","Bearer");
        response.getWriter().write("{\"code\":\""+code+"\"}");
    }
}
