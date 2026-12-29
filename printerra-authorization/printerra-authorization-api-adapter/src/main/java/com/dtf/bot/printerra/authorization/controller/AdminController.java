package com.dtf.bot.printerra.authorization.controller;

import com.dtf.bot.printerra.authorization.api.AdminApi;
import com.dtf.bot.printerra.authorization.dto.AccessDirectoryResponse;
import com.dtf.bot.printerra.authorization.dto.AccessRoleRequest;
import com.dtf.bot.printerra.authorization.dto.AccessUserRequest;
import com.dtf.bot.printerra.authorization.dto.DefaultExecutorRequest;
import com.dtf.bot.printerra.authorization.exception.InvalidAccessTokenException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth/admin")
public class AdminController {
    private final AdminApi api;
    public AdminController(AdminApi api){this.api=api;}
    @GetMapping("/users") public ResponseEntity<AccessDirectoryResponse> list(@RequestHeader(name=HttpHeaders.AUTHORIZATION,required=false) String header){
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(api.list(token(header)));
    }
    @PostMapping("/users") public ResponseEntity<Void> add(@RequestHeader(name=HttpHeaders.AUTHORIZATION,required=false) String header,
            @RequestBody AccessUserRequest request){
        api.add(token(header),request);return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
    @PatchMapping("/users/{id}") public ResponseEntity<Void> change(@RequestHeader(name=HttpHeaders.AUTHORIZATION,required=false) String header,
            @PathVariable("id") String id,@RequestBody AccessRoleRequest request){
        api.changeRole(token(header),id,request);return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
    @DeleteMapping("/users/{id}") public ResponseEntity<Void> remove(@RequestHeader(name=HttpHeaders.AUTHORIZATION,required=false) String header,
            @PathVariable("id") String id){
        api.remove(token(header),id);return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
    @PutMapping("/default-executor") public ResponseEntity<Void> setDefault(@RequestHeader(name=HttpHeaders.AUTHORIZATION,required=false) String header,
            @RequestBody DefaultExecutorRequest request){
        api.setDefaultExecutor(token(header),request);return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
    private static String token(String header){
        if(header==null||header.length()<=7||header.length()>4103||!header.regionMatches(true,0,"Bearer ",0,7))
            throw new InvalidAccessTokenException("Требуется Bearer-токен");
        return header.substring(7);
    }
}
