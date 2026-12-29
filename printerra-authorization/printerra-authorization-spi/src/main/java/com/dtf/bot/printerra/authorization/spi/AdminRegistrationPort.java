package com.dtf.bot.printerra.authorization.spi;

import com.dtf.bot.printerra.authorization.dto.AccessDirectoryResponse;
import com.dtf.bot.printerra.authorization.dto.AccessRoleRequest;
import com.dtf.bot.printerra.authorization.dto.AccessUserRequest;
import com.dtf.bot.printerra.authorization.dto.DefaultExecutorRequest;

public interface AdminRegistrationPort {
    AccessDirectoryResponse list(long actor);
    void add(long actor,AccessUserRequest request);
    void changeRole(long actor,String id,AccessRoleRequest request);
    void remove(long actor,String id);
    void setDefaultExecutor(long actor,DefaultExecutorRequest request);
}
