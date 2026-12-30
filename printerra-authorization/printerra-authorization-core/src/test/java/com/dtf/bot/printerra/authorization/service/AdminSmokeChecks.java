package com.dtf.bot.printerra.authorization.service;

import com.dtf.bot.printerra.authorization.api.AuthorizationApi;
import com.dtf.bot.printerra.authorization.dto.*;
import com.dtf.bot.printerra.authorization.enums.UserRole;
import com.dtf.bot.printerra.authorization.exception.AccessDeniedException;
import com.dtf.bot.printerra.authorization.exception.InvalidAccessTokenException;
import com.dtf.bot.printerra.authorization.exception.InvalidRequestException;
import com.dtf.bot.printerra.authorization.model.UserProfile;
import com.dtf.bot.printerra.authorization.spi.AdminRegistrationPort;

import java.util.List;
import java.util.UUID;

public final class AdminSmokeChecks {
    public static void main(String[] args){runAll();System.out.println("Authorization admin smoke checks passed");}
    public static void runAll(){
        var role=new UserRole[]{UserRole.USER};var calls=new long[]{0};var defaultId=new String[]{"101"};
        var auth=new AuthorizationApi(){
            public LoginResponse login(TelegramLoginRequest request){throw new AssertionError();}
            public UserProfile me(String token){
                if(!"verified".equals(token))throw new InvalidAccessTokenException("Invalid");
                return new UserProfile(UUID.randomUUID(),101L,"Test",null,null,role[0],true);
            }
        };
        var registration=new AdminRegistrationPort(){
            public AccessDirectoryResponse list(long actor){calls[0]=actor;return new AccessDirectoryResponse(defaultId[0],List.of());}
            public void add(long actor,AccessUserRequest request){calls[0]=actor;}
            public void changeRole(long actor,String id,AccessRoleRequest request){calls[0]=actor;}
            public void remove(long actor,String id){calls[0]=actor;}
            public void setDefaultExecutor(long actor,DefaultExecutorRequest request){calls[0]=actor;defaultId[0]=request.telegramId().isEmpty()?null:request.telegramId();}
        };
        var service=new AdminService(auth,registration);
        expect(AccessDeniedException.class,()->service.list("verified"));
        role[0]=UserRole.EXECUTOR;
        expect(AccessDeniedException.class,()->service.add("verified",new AccessUserRequest("202","ADMIN")));
        if(calls[0]!=0)throw new AssertionError("Non-admin forwarded");
        role[0]=UserRole.ADMIN;
        expect(InvalidAccessTokenException.class,()->service.remove("forged","202"));
        expect(InvalidRequestException.class,()->service.changeRole("verified","202",new AccessRoleRequest("SUPERADMIN")));
        service.add("verified",new AccessUserRequest("202","USER"));
        if(calls[0]!=101)throw new AssertionError("Actor not derived from token");
        service.setDefaultExecutor("verified",new DefaultExecutorRequest(""));
        if(service.list("verified").defaultExecutorId()!=null)throw new AssertionError("Optional designation not cleared");
        expect(InvalidRequestException.class,()->service.setDefaultExecutor("verified",new DefaultExecutorRequest(null)));
        role[0]=UserRole.USER;
        expect(AccessDeniedException.class,()->service.remove("verified","202"));
        expect(AccessDeniedException.class,()->service.setDefaultExecutor("verified",new DefaultExecutorRequest("")));

    }
    private static void expect(Class<? extends RuntimeException> type,Runnable task){
        try{task.run();}catch(RuntimeException e){if(type.isInstance(e))return;throw e;}
        throw new AssertionError("Expected "+type);
    }
}
