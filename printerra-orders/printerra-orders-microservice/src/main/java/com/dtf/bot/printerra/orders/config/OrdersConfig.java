package com.dtf.bot.printerra.orders.config;

import com.dtf.bot.printerra.orders.api.*;
import com.dtf.bot.printerra.orders.client.NotificationsClientAdapter;
import com.dtf.bot.printerra.orders.client.RegistrationClientAdapter;
import com.dtf.bot.printerra.orders.mapper.OrderMapper;
import com.dtf.bot.printerra.orders.mapper.PrintSizeMapper;
import com.dtf.bot.printerra.orders.repository.JdbcOrderRepositoryAdapter;
import com.dtf.bot.printerra.orders.repository.JdbcOutboxRepositoryAdapter;
import com.dtf.bot.printerra.orders.scheduler.OutboxWorker;
import com.dtf.bot.printerra.orders.security.*;
import com.dtf.bot.printerra.orders.service.DownloadTicketService;
import com.dtf.bot.printerra.orders.service.InternalOrderService;
import com.dtf.bot.printerra.orders.service.OrderService;
import com.dtf.bot.printerra.orders.service.OutboxDeliveryService;
import com.dtf.bot.printerra.orders.spi.*;
import com.dtf.bot.printerra.orders.storage.LocalFileStorageAdapter;
import com.dtf.bot.printerra.orders.validation.OrderValidator;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;

@Configuration(proxyBeanMethods=false)
@EnableScheduling
@EnableConfigurationProperties(OrdersProperties.class)
public class OrdersConfig {
    @Bean Clock ordersClock(){return Clock.systemUTC();}
    @Bean PrintSizeMapper printSizeMapper(){return new PrintSizeMapper();}
    @Bean OrderMapper orderMapper(PrintSizeMapper sizes){return new OrderMapper(sizes);}
    @Bean OrderAccessPolicy orderAccessPolicy(){return new OrderAccessPolicy();}
    @Bean OrderValidator orderValidator(PrintSizeMapper sizes,OrdersProperties p){
        return new OrderValidator(sizes,p.maxFiles(),p.maxFileSizeBytes(),p.maxTotalBytes());
    }
    @Bean OrderRepositoryPort orderRepository(NamedParameterJdbcTemplate jdbc,PlatformTransactionManager tx){
        return new JdbcOrderRepositoryAdapter(jdbc,tx);
    }
    @Bean OutboxRepositoryPort outboxRepository(NamedParameterJdbcTemplate jdbc){return new JdbcOutboxRepositoryAdapter(jdbc);}
    @Bean FileStoragePort fileStorage(OrdersProperties p){return new LocalFileStorageAdapter(Path.of(p.storageRoot()));}
    @Bean TokenVerifierPort verifier(OrdersProperties p,Clock clock){
        return new JwtVerifierAdapter(PublicKeyLoader.load(Path.of(p.jwtPublicKeyPath())),p.jwtIssuer(),p.jwtAudience(),clock);
    }
    @Bean RegistrationPort registration(OrdersProperties p){
        validateTokens(p);
        return new RegistrationClientAdapter(client(p.registrationBaseUrl(),p.registrationToken()));
    }
    @Bean NotificationsPort notifications(OrdersProperties p){
        validateTokens(p);
        return new NotificationsClientAdapter(client(p.notificationsBaseUrl(),p.notificationsToken()));
    }
    @Bean OrderAuthenticationService authentication(TokenVerifierPort tokens,RegistrationPort registration){
        return new OrderAuthenticationService(tokens,registration);
    }
    @Bean OrdersApi ordersApi(OrderRepositoryPort repo,FileStoragePort storage,RegistrationPort registration,
            OrderAccessPolicy policy,OrderValidator validator,OrderMapper mapper,Clock clock){
        return new OrderService(repo,storage,registration,policy,validator,mapper,clock);
    }
    @Bean DownloadTicketApi downloadTicketApi(OrdersApi orders, OrderAuthenticationService authentication, Clock clock) {
        return new DownloadTicketService(orders, authentication, clock);
    }
    @Bean InternalOrdersApi internalOrdersApi(OrderRepositoryPort repo,OrderAuthenticationService authentication,
            OrderAccessPolicy policy,OrderValidator validator,Clock clock){
        return new InternalOrderService(repo,authentication,policy,validator,clock);
    }
    @Bean OutboxDeliveryApi outboxDelivery(OutboxRepositoryPort repo,NotificationsPort notifications,Clock clock,OrdersProperties p){
        if(p.outboxDelayMs()<500)throw new IllegalArgumentException("Outbox delay must be >=500 ms");
        return new OutboxDeliveryService(repo,notifications,clock);
    }
    @Bean OutboxWorker outboxWorker(OutboxDeliveryApi delivery){return new OutboxWorker(delivery);}
    @Bean FilterRegistrationBean<EmployeeAuthenticationFilter> employeeAuthenticationFilter(OrderAuthenticationApi auth){
        var bean=new FilterRegistrationBean<EmployeeAuthenticationFilter>();
        bean.setFilter(new EmployeeAuthenticationFilter(auth));bean.addUrlPatterns("/api/v1/orders/*");bean.setOrder(1);
        return bean;
    }
    @Bean FilterRegistrationBean<InternalRequestFilter> internalRequestFilter(OrdersProperties p){
        var bean=new FilterRegistrationBean<InternalRequestFilter>();
        bean.setFilter(new InternalRequestFilter(p.incomingNotificationsToken()));bean.addUrlPatterns("/internal/*");bean.setOrder(1);
        return bean;
    }
    private void validateTokens(OrdersProperties p){
        checkToken(p.registrationToken());checkToken(p.notificationsToken());checkToken(p.incomingNotificationsToken());
        if(p.registrationToken().equals(p.notificationsToken()) || p.registrationToken().equals(p.incomingNotificationsToken())
                || p.notificationsToken().equals(p.incomingNotificationsToken()))
            throw new IllegalArgumentException("Different internal tokens required");
    }
    private void checkToken(String token){
        if(token==null||token.length()<32||token.startsWith("REPLACE_")||token.codePoints().anyMatch(Character::isWhitespace))
            throw new IllegalArgumentException("Strong service tokens required");
    }
    private RestClient client(String url,String token){
        URI base=URI.create(url);
        if(!("http".equals(base.getScheme())||"https".equals(base.getScheme()))||base.getHost()==null
                ||base.getUserInfo()!=null||base.getQuery()!=null||base.getFragment()!=null
                ||!(base.getPath().isEmpty()||"/".equals(base.getPath())))throw new IllegalArgumentException("Invalid internal base URL");
        var http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).followRedirects(HttpClient.Redirect.NEVER).build();
        var factory=new JdkClientHttpRequestFactory(http);factory.setReadTimeout(Duration.ofSeconds(5));
        return RestClient.builder().baseUrl(base.toString()).requestFactory(factory)
                .defaultHeader(HttpHeaders.AUTHORIZATION,"Bearer "+token).build();
    }
}
