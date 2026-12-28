package com.dtf.bot.printerra.authorization.model;

public record IssuedToken(String value, long expiresInSeconds) {
    @Override
    public String toString() {
        return "IssuedToken[value=REDACTED, expiresInSeconds=" + expiresInSeconds + "]";
    }
}
