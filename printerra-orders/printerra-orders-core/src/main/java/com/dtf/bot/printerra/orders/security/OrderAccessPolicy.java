package com.dtf.bot.printerra.orders.security;
import com.dtf.bot.printerra.orders.enums.UserRole;
import com.dtf.bot.printerra.orders.exception.AccessDeniedException;
import com.dtf.bot.printerra.orders.model.*;
public class OrderAccessPolicy {
    public void requireEmployee(Actor actor) {
        if (actor == null || actor.userId() == null || actor.telegramId() == null
                || actor.telegramId() <= 0 || actor.role() == null) throw denied();
    }
    public void requireEditor(Actor actor, Order order) {
        requireEmployee(actor);
        if (!actor.userId().equals(order.creatorUserId()) && !isExecutor(actor, order)) throw denied();
    }
    public void requireExecutor(Actor actor, Order order) {
        requireEmployee(actor);
        if (!isExecutor(actor, order)) throw denied();
    }
    private boolean isExecutor(Actor actor, Order order) {
        return actor.role() == UserRole.EXECUTOR && actor.telegramId() == order.executorTelegramId();
    }
    private AccessDeniedException denied() { return new AccessDeniedException("Недостаточно прав для операции"); }
}
