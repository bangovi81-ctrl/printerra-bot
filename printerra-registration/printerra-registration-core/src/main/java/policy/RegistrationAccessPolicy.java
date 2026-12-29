package policy;

import enums.UserRole;
import exception.UserNotAllowedException;
import model.AccessSettings;
import repository.AccessSettingsPort;

import java.util.function.Supplier;

/** Runtime settings are committed to disk before publishing the new snapshot. */
public class RegistrationAccessPolicy {
    private final AccessSettingsPort store;
    private volatile AccessSettings settings;
    public RegistrationAccessPolicy(AccessSettingsPort store, Supplier<AccessSettings> initial){
        this.store=store; this.settings=store.loadOrInitialize(initial);
    }
    public AccessSettings snapshot(){return settings;}
    public boolean isAllowed(Long id){return id!=null&&settings.roles().containsKey(id);}
    public UserRole resolveRole(Long id){
        UserRole role=id==null?null:settings.roles().get(id);
        if(role==null)throw new UserNotAllowedException("Доступ запрещён");
        return role;
    }
    public Long getExecutorUserId(){return settings.defaultExecutorId();}
    public synchronized void replace(AccessSettings next){store.save(next);settings=next;}
}
