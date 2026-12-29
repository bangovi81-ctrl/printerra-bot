package dto;
import enums.UserRole;
public record AccessUserResponse(String telegramId,UserRole role,String firstName,String lastName,String username,
                                 boolean registered,boolean profileActive) {}
