package com.dtf.bot.printerra.authorization.api;

import com.dtf.bot.printerra.authorization.dto.TelegramLoginRequest;
import com.dtf.bot.printerra.authorization.dto.LoginResponse;
import com.dtf.bot.printerra.authorization.model.UserProfile;

public interface AuthorizationApi {
    LoginResponse login(TelegramLoginRequest request);

    UserProfile me(String accessToken);
}
