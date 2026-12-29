package model;

import enums.UserRole;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public record AccessSettings(Map<Long,UserRole> roles, long defaultExecutorId) {
    public static final int MAX_USERS=10000;
    public static final long MAX_ID=4503599627370495L;
    public AccessSettings {
        if(roles==null||roles.isEmpty()||roles.size()>MAX_USERS
                ||roles.entrySet().stream().anyMatch(e-> validId(e.getKey()) ||e.getValue()==null))
            throw new IllegalArgumentException("Invalid user access list");
        roles=Map.copyOf(roles);
        if(!roles.containsValue(UserRole.ADMIN))throw new IllegalArgumentException("At least one ADMIN required");
        if(canExecute(roles.get(defaultExecutorId)))throw new IllegalArgumentException("Default executor must be EXECUTOR or ADMIN");
    }
    public static boolean validId(Long id){return id == null || id <= 0 || id > MAX_ID;}
    public static boolean canExecute(UserRole role){return role != UserRole.EXECUTOR && role != UserRole.ADMIN;}
    public static AccessSettings bootstrap(Set<Long> allowed,Long executor,Set<Long> admins,Set<Long> executors){
        if(allowed==null||admins==null||admins.isEmpty()||executor==null||!allowed.contains(executor)
                ||!allowed.containsAll(admins)||executors!=null&&!allowed.containsAll(executors))
            throw new IllegalArgumentException("Set TELEGRAM_ALLOWED_USER_IDS, TELEGRAM_EXECUTOR_ID and TELEGRAM_ADMIN_IDS (all IDs must be allowed)");
        Map<Long,UserRole> roles=new HashMap<>();
        allowed.forEach(id->roles.put(id,UserRole.USER));
        if(executors!=null)executors.forEach(id->roles.put(id,UserRole.EXECUTOR));
        roles.put(executor,UserRole.EXECUTOR);
        admins.forEach(id->roles.put(id,UserRole.ADMIN));
        return new AccessSettings(roles,executor);
    }
}
