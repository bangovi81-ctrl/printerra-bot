package com.dtf.bot.printerra.authorization.client;

import com.dtf.bot.printerra.authorization.dto.AccessDirectoryResponse;
import com.dtf.bot.printerra.authorization.dto.AccessRoleRequest;
import com.dtf.bot.printerra.authorization.dto.AccessUserRequest;
import com.dtf.bot.printerra.authorization.dto.DefaultExecutorRequest;
import com.dtf.bot.printerra.authorization.exception.*;
import com.dtf.bot.printerra.authorization.model.TelegramUser;
import com.dtf.bot.printerra.authorization.model.UserProfile;
import com.dtf.bot.printerra.authorization.spi.AdminRegistrationPort;
import com.dtf.bot.printerra.authorization.spi.RegistrationPort;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.Objects;
import java.util.function.Supplier;

public class RegistrationClientAdapter implements RegistrationPort,AdminRegistrationPort {
    private final RestClient client;

    public RegistrationClientAdapter(RestClient client) {
        this.client = Objects.requireNonNull(client);
    }

    @Override
    public UserProfile registerOrGet(TelegramUser telegramUser) {
        return call(() -> client.post()
                .uri("/internal/users/register")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(telegramUser)
                .retrieve().body(UserProfile.class), false);
    }

    @Override
    public UserProfile getUserByTelegramId(Long telegramId) {
        return call(() -> client.get()
                .uri("/internal/users/telegram/{telegramId}", telegramId)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve().body(UserProfile.class), true);
    }

    private static final String ADMIN_HEADER="X-Admin-Telegram-Id";
    private static final String ADMIN_PATH="/internal/admin";

    @Override public AccessDirectoryResponse list(long actor){
        return adminCall(()->{
            var response=client.get().uri(ADMIN_PATH+"/users").header(ADMIN_HEADER,Long.toString(actor))
                    .accept(MediaType.APPLICATION_JSON).retrieve().body(AccessDirectoryResponse.class);
            if(response==null||response.users()==null||response.defaultExecutorId()==null)throw unavailable();
            return response;
        });
    }
    @Override public void add(long actor,AccessUserRequest request){
        adminCall(()->client.post().uri(ADMIN_PATH+"/users").header(ADMIN_HEADER,Long.toString(actor))
                .contentType(MediaType.APPLICATION_JSON).body(request).retrieve().toBodilessEntity());
    }
    @Override public void changeRole(long actor,String id,AccessRoleRequest request){
        adminCall(()->client.patch().uri(ADMIN_PATH+"/users/{id}",id).header(ADMIN_HEADER,Long.toString(actor))
                .contentType(MediaType.APPLICATION_JSON).body(request).retrieve().toBodilessEntity());
    }
    @Override public void remove(long actor,String id){
        adminCall(()->client.delete().uri(ADMIN_PATH+"/users/{id}",id).header(ADMIN_HEADER,Long.toString(actor))
                .retrieve().toBodilessEntity());
    }
    @Override public void setDefaultExecutor(long actor,DefaultExecutorRequest request){
        adminCall(()->client.put().uri(ADMIN_PATH+"/default-executor").header(ADMIN_HEADER,Long.toString(actor))
                .contentType(MediaType.APPLICATION_JSON).body(request).retrieve().toBodilessEntity());
    }
    private static <T> T adminCall(Supplier<T> request){
        try{return request.get();}
        catch(RestClientResponseException ex){
            int status=ex.getStatusCode().value();
            if(status==403)throw new AccessDeniedException("Доступ администратора запрещён");
            if(status==400)throw new InvalidRequestException("Некорректный Telegram ID или роль");
            if(status==404)throw new AdminUserNotFoundException("Пользователь не найден");
            if(status==409){
                String message="Операция конфликтует с текущими настройками доступа";
                // Only these known, non-sensitive messages can be forwarded across the boundary.
                try{
                    var detail=ex.getResponseBodyAs(ProblemDetail.class);
                    if(detail!=null&&java.util.Set.of("Пользователь уже добавлен","Достигнут лимит пользователей",
                            "Нельзя изменить свою роль","Нельзя удалить собственный доступ",
                            "Сначала назначьте другого исполнителя по умолчанию","Нужна роль EXECUTOR или ADMIN",
                            "Исполнитель должен сначала войти в приложение").contains(detail.getDetail()))message=detail.getDetail();
                }catch(RuntimeException ignored){}
                throw new AccessConflictException(message);
            }
            throw unavailable();
        }catch(RestClientException ex){throw unavailable();}
    }

    private static UserProfile call(Supplier<UserProfile> request, boolean lookup) {
        try {
            UserProfile profile = request.get();
            if (profile == null) throw unavailable();
            return profile;
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            if (status == 403 || (lookup && status == 404)) {
                throw new AccessDeniedException("Пользователь не имеет доступа");
            }
            // 401 here means invalid service credentials, not a failed user login.
            // Do not expose upstream response bodies, URLs or credentials.
            throw unavailable();
        } catch (RestClientException ex) {
            throw unavailable();
        }
    }

    private static RegistrationUnavailableException unavailable() {
        return new RegistrationUnavailableException("Сервис регистрации недоступен");
    }
}
