package com.dtf.bot.printerra.notifications.exception;

public class TelegramDeliveryException extends RuntimeException {
    private final boolean retryable;
    private final long retryAfterSeconds;
    private final String code;

    public TelegramDeliveryException(String code, boolean retryable, long retryAfterSeconds) {
        super(code);
        this.code = code;
        this.retryable = retryable;
        this.retryAfterSeconds = Math.max(0, retryAfterSeconds);
    }
    public String code() { return code; }
    public boolean retryable() { return retryable; }
    public long retryAfterSeconds() { return retryAfterSeconds; }
}
