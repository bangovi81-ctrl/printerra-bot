package api;

import dto.AccessDirectoryResponse;
import dto.AccessRoleRequest;
import dto.AccessUserRequest;
import dto.DefaultExecutorRequest;

public interface AccessAdministrationApi {
    AccessDirectoryResponse list(long actor);
    void add(long actor, AccessUserRequest request);
    void changeRole(long actor, String id, AccessRoleRequest request);
    void remove(long actor,String id);
    void setDefaultExecutor(long actor, DefaultExecutorRequest request);
}
