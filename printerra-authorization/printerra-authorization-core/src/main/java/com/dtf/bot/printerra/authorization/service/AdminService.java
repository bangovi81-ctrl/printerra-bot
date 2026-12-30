package com.dtf.bot.printerra.authorization.service;

import com.dtf.bot.printerra.authorization.api.AdminApi;
import com.dtf.bot.printerra.authorization.api.AuthorizationApi;
import com.dtf.bot.printerra.authorization.dto.AccessDirectoryResponse;
import com.dtf.bot.printerra.authorization.dto.AccessRoleRequest;
import com.dtf.bot.printerra.authorization.dto.AccessUserRequest;
import com.dtf.bot.printerra.authorization.dto.DefaultExecutorRequest;
import com.dtf.bot.printerra.authorization.enums.UserRole;
import com.dtf.bot.printerra.authorization.exception.AccessDeniedException;
import com.dtf.bot.printerra.authorization.exception.InvalidRequestException;
import com.dtf.bot.printerra.authorization.spi.AdminRegistrationPort;

public final class AdminService implements AdminApi {
    private final AuthorizationApi authentication;
    private final AdminRegistrationPort registration;
    public AdminService(AuthorizationApi authentication, AdminRegistrationPort registration){
        this.authentication=authentication;this.registration=registration;
    }
    private long admin(String token){
        // Signature, expiry, current profile and current role are verified by me().
        var user=authentication.me(token);
        if(user.role()!=UserRole.ADMIN)throw new AccessDeniedException("Требуется роль ADMIN");
        return user.telegramId();
    }
    public AccessDirectoryResponse list(String token){return registration.list(admin(token));}
    public void add(String token,AccessUserRequest request){
        long actor=admin(token);
        if(request==null)throw new InvalidRequestException("Некорректные данные");
        validateId(request.telegramId());validateRole(request.role());
        registration.add(actor,request);
    }
    public void changeRole(String token,String id,AccessRoleRequest request){
        long actor=admin(token);validateId(id);
        if(request==null)throw new InvalidRequestException("Некорректные данные");
        validateRole(request.role());registration.changeRole(actor,id,request);
    }
    public void remove(String token,String id){long actor=admin(token);validateId(id);registration.remove(actor,id);}
    public void setDefaultExecutor(String token,DefaultExecutorRequest request){
        long actor=admin(token);
        if(request==null)throw new InvalidRequestException("Некорректные данные");
        if(!"".equals(request.telegramId()))validateId(request.telegramId());
        registration.setDefaultExecutor(actor,request);
    }
    private static void validateId(String id){
        if(id==null||!id.matches("[1-9][0-9]{0,15}")||Long.parseLong(id)>4503599627370495L)
            throw new InvalidRequestException("Некорректный Telegram ID");
    }
    private static void validateRole(String role){
        try{UserRole.valueOf(role);}catch(IllegalArgumentException|NullPointerException ex){
            throw new InvalidRequestException("Некорректная роль");
        }
    }
}
