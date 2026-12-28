package controller;

import api.RegistrationApi;
import dto.RegistrationRequest;
import dto.RegistrationResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/users")
public class RegistrationController {
    private final RegistrationApi registrationApi;

    public RegistrationController(RegistrationApi registrationApi) {
        this.registrationApi = registrationApi;
    }

    @PostMapping("/register")
    public RegistrationResponse registerOrGet(@RequestBody RegistrationRequest request) {
        return registrationApi.registerOrGet(request);
    }

    @GetMapping("/telegram/{telegramId}")
    public RegistrationResponse getUserByTelegramId(@PathVariable("telegramId") Long telegramId) {
        return registrationApi.getUserByTelegramId(telegramId);
    }

    @GetMapping("/telegram/{telegramId}/allowed")
    public boolean isUserAllowed(@PathVariable("telegramId") Long telegramId) {
        return registrationApi.isUserAllowed(telegramId);
    }

    @GetMapping("/executor")
    public Long getDefaultExecutorId() {
        return registrationApi.getDefaultExecutorId();
    }
}
