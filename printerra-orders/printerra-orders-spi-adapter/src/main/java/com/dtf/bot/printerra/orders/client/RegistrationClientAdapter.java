package com.dtf.bot.printerra.orders.client;
import com.dtf.bot.printerra.orders.exception.*;
import com.dtf.bot.printerra.orders.model.RegisteredUser;
import com.dtf.bot.printerra.orders.spi.RegistrationPort;
import org.springframework.http.MediaType;
import org.springframework.web.client.*;
import java.util.function.Supplier;
public class RegistrationClientAdapter implements RegistrationPort {
    private final RestClient client;
    public RegistrationClientAdapter(RestClient client){this.client=client;}
    @Override public RegisteredUser getUserByTelegramId(long id){
        return call(()->client.get().uri("/internal/users/telegram/{id}",id)
                .accept(MediaType.APPLICATION_JSON).retrieve().body(RegisteredUser.class),true);
    }
    @Override public Long getDefaultExecutorId(){
        return call(()->client.get().uri("/internal/users/executor")
                .accept(MediaType.APPLICATION_JSON).retrieve().body(Long.class),false);
    }
    private <T>T call(Supplier<T> request,boolean lookup){
        try {
            T result=request.get();
            if(result==null) throw unavailable();
            return result;
        } catch(RestClientResponseException ex){
            if(lookup && (ex.getStatusCode().value()==403 || ex.getStatusCode().value()==404))
                throw new AccessDeniedException("Пользователь не зарегистрирован или не имеет доступа");
            throw unavailable();
        } catch(RestClientException ex){throw unavailable();}
    }
    private RegistrationUnavailableException unavailable(){return new RegistrationUnavailableException("Registration недоступен");}
}
