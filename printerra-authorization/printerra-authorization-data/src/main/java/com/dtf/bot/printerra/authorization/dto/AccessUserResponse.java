package com.dtf.bot.printerra.authorization.dto;
import com.dtf.bot.printerra.authorization.enums.UserRole;
public record AccessUserResponse(String telegramId,UserRole role,String firstName,String lastName,String username,
                                 boolean registered,boolean profileActive) {}
