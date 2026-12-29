package com.dtf.bot.printerra.authorization.api;

import com.dtf.bot.printerra.authorization.dto.AccessDirectoryResponse;
import com.dtf.bot.printerra.authorization.dto.AccessRoleRequest;
import com.dtf.bot.printerra.authorization.dto.AccessUserRequest;
import com.dtf.bot.printerra.authorization.dto.DefaultExecutorRequest;

public interface AdminApi {
    AccessDirectoryResponse list(String token);
    void add(String token, AccessUserRequest request);
    void changeRole(String token, String id, AccessRoleRequest request);
    void remove(String token,String id);
    void setDefaultExecutor(String token, DefaultExecutorRequest request);
}
