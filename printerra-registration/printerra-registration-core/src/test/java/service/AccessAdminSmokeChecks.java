package service;

import dto.AccessRoleRequest;
import dto.AccessUserRequest;
import dto.DefaultExecutorRequest;
import dto.RegistrationRequest;
import enums.UserRole;
import exception.AccessConflictException;
import exception.AccessStorageException;
import exception.InvalidUserException;
import exception.UserNotAllowedException;
import model.AccessSettings;
import policy.RegistrationAccessPolicy;
import validation.UserValidator;

import java.util.Set;

public final class AccessAdminSmokeChecks {
    public static void main(String[] args){runAll();System.out.println("Access administration smoke checks passed");}
    public static void runAll(){
        var repo=new RegistrationSmokeChecks.InMemoryRepository();
        var store=new RegistrationSmokeChecks.MemorySettings();
        var policy=new RegistrationAccessPolicy(store,()->AccessSettings.bootstrap(Set.of(101L,202L,303L),202L,Set.of(101L),Set.of()));
        var auth=new RegistrationService(repo,new UserValidator(),policy);
        var admin=new AccessAdministrationService(policy,repo);
        expect(UserNotAllowedException.class,()->admin.list(101L)); // Not registered yet.
        auth.registerOrGet(new RegistrationRequest(101L,"Admin",null,null));
        auth.registerOrGet(new RegistrationRequest(202L,"Executor",null,null));
        auth.registerOrGet(new RegistrationRequest(303L,"Employee",null,null));
        expect(UserNotAllowedException.class,()->admin.list(303L));
        expect(UserNotAllowedException.class,()->admin.add(202L,new AccessUserRequest("404","ADMIN")));
        check(admin.list(101L).users().size()==3,"Initial roster");
        admin.add(101L,new AccessUserRequest("404","USER"));
        check(admin.list(101L).users().stream().anyMatch(u->u.telegramId().equals("404")&&!u.registered()),"New user appears before login");
        check(!auth.isUserAllowed(404L),"Not registered");
        var user=auth.registerOrGet(new RegistrationRequest(404L,"New",null,null));
        check(user.role()==UserRole.USER,"Allowed first login");
        admin.changeRole(101L,"404",new AccessRoleRequest("EXECUTOR"));
        check(auth.getUserByTelegramId(404L).role()==UserRole.EXECUTOR,"Role immediately updates");
        expect(AccessConflictException.class,()->admin.remove(101L,"202"));
        expect(AccessConflictException.class,()->admin.changeRole(101L,"202",new AccessRoleRequest("USER")));
        expect(AccessConflictException.class,()->admin.remove(101L,"101"));
        expect(AccessConflictException.class,()->admin.changeRole(101L,"101",new AccessRoleRequest("USER")));
        admin.setDefaultExecutor(101L,new DefaultExecutorRequest("404"));
        check(auth.getDefaultExecutorId()==404L,"New default");
        admin.remove(101L,"202");
        expect(UserNotAllowedException.class,()->auth.getUserByTelegramId(202L));
        check(repo.users.containsKey(202L),"Profile retained");
        admin.add(101L,new AccessUserRequest("202","ADMIN"));
        check(auth.getUserByTelegramId(202L).role()==UserRole.ADMIN,"Regrant with new role");
        check(admin.list(202L).users().size()==4,"New admin can manage users");
        expect(InvalidUserException.class,()->admin.add(101L,new AccessUserRequest("1\nTELEGRAM_ADMIN_IDS=2","USER")));
        admin.remove(101L,"202");
        expect(UserNotAllowedException.class,()->admin.remove(202L,"303"));
        var reopened=new RegistrationAccessPolicy(store,()->{throw new AssertionError("Bootstrap replaced existing data");});
        check(reopened.getExecutorUserId()==404L&&!reopened.isAllowed(202L),"Reloaded saved settings");
        var failing=new RegistrationAccessPolicy(new repository.AccessSettingsPort(){
            public AccessSettings loadOrInitialize(java.util.function.Supplier<AccessSettings> initial){return policy.snapshot();}
            public void save(AccessSettings next){throw new AccessStorageException("Disk failure",null);}
        },policy::snapshot);
        var failingAdmin=new AccessAdministrationService(failing,repo);
        expect(AccessStorageException.class,()->failingAdmin.add(101L,new AccessUserRequest("505","USER")));
        check(!failing.isAllowed(505L),"Failed persistence does not grant permission");
    }
    static void check(boolean v,String message){if(!v)throw new AssertionError(message);}
    static void expect(Class<? extends Throwable> type,Runnable action){try{action.run();}catch(Throwable e){if(type.isInstance(e))return;throw new AssertionError("Wrong exception",e);}throw new AssertionError("Expected "+type.getName());}
}
