package com.dtf.bot.printerra.authorization.dto;

public record TelegramLoginRequest(String initData) {
    @Override
    public String toString() {
        return "TelegramLoginRequest[initData=REDACTED]";
    }
}
