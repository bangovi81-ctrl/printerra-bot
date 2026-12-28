package com.dtf.bot.printerra.authorization.dto;

import com.dtf.bot.printerra.authorization.model.UserProfile;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        UserProfile user
) {
    @Override
    public String toString() {
        return "LoginResponse[accessToken=REDACTED, tokenType=" + tokenType
                + ", expiresIn=" + expiresIn + "]";
    }
}
