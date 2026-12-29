package controller;

import api.AccessAdministrationApi;
import dto.AccessDirectoryResponse;
import dto.AccessRoleRequest;
import dto.AccessUserRequest;
import dto.DefaultExecutorRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/admin")
public class AccessAdministrationController {
    private final AccessAdministrationApi api;
    public AccessAdministrationController(AccessAdministrationApi api){this.api=api;}

    @GetMapping("/users") public ResponseEntity<AccessDirectoryResponse> list(@RequestHeader("X-Admin-Telegram-Id") long actor){
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(api.list(actor));
    }
    @PostMapping("/users") public ResponseEntity<Void> add(@RequestHeader("X-Admin-Telegram-Id") long actor,@RequestBody AccessUserRequest request){
        api.add(actor,request);return ResponseEntity.noContent().build();
    }
    @PatchMapping("/users/{id}") public ResponseEntity<Void> change(@RequestHeader("X-Admin-Telegram-Id") long actor,@PathVariable("id") String id,@RequestBody AccessRoleRequest request){
        api.changeRole(actor,id,request);return ResponseEntity.noContent().build();
    }
    @DeleteMapping("/users/{id}") public ResponseEntity<Void> remove(@RequestHeader("X-Admin-Telegram-Id") long actor,@PathVariable("id") String id){
        api.remove(actor,id);return ResponseEntity.noContent().build();
    }
    @PutMapping("/default-executor") public ResponseEntity<Void> setDefault(@RequestHeader("X-Admin-Telegram-Id") long actor,@RequestBody DefaultExecutorRequest request){
        api.setDefaultExecutor(actor,request);return ResponseEntity.noContent().build();
    }
}
