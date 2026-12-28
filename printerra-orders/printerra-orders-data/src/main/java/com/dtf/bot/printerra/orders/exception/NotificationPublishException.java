package com.dtf.bot.printerra.orders.exception;

public class NotificationPublishException extends RuntimeException {
    private final boolean permanent;
    public NotificationPublishException(String code, boolean permanent) {
        super(code); this.permanent = permanent;
    }
    public boolean permanent() { return permanent; }
}
