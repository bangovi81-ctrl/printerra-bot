package com.dtf.bot.printerra.orders.exception;

public class OrderAlreadyExistsException extends RuntimeException {
    public OrderAlreadyExistsException(String message) { super(message); }
}
