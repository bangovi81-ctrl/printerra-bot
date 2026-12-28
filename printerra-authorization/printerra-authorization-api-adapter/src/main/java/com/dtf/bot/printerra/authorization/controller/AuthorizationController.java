package com.dtf.bot.printerra.authorization.controller;

import com.dtf.bot.printerra.authorization.api.AuthorizationApi;
import com.dtf.bot.printerra.authorization.dto.LoginResponse;
import com.dtf.bot.printerra.authorization.dto.TelegramLoginRequest;
import com.dtf.bot.printerra.authorization.exception.InvalidAccessTokenException;
import com.dtf.bot.printerra.authorization.model.UserProfile;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthorizationController {
    private final AuthorizationApi authorizationApi;

    public AuthorizationController(AuthorizationApi authorizationApi) {
        this.authorizationApi = authorizationApi;
    }

    @PostMapping("/telegram")
    public ResponseEntity<LoginResponse> login(@RequestBody TelegramLoginRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(authorizationApi.login(request));
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfile> me(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String header) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(authorizationApi.me(bearerToken(header)));
    }

    private String bearerToken(String header) {
        if (header == null || !header.regionMatches(true, 0, "Bearer ", 0, 7)
                || header.length() <= 7 || header.length() > 4103) {
            throw new InvalidAccessTokenException("Требуется Bearer-токен");
        }
        return header.substring(7);
    }
}
