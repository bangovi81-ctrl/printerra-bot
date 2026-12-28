package com.dtf.bot.printerra.orders.api;
import com.dtf.bot.printerra.orders.model.Actor;
public interface OrderAuthenticationApi { Actor authenticate(String authorizationHeader); }
