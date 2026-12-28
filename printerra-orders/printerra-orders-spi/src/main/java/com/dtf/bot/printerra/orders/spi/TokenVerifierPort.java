package com.dtf.bot.printerra.orders.spi;
import com.dtf.bot.printerra.orders.model.Actor;
public interface TokenVerifierPort { Actor verify(String token); }
