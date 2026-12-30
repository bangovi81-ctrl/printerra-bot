package com.dtf.bot.printerra.orders.model;
import com.dtf.bot.printerra.orders.enums.MugPosition;
public record FilePrintDetails(String printSize, MugPosition mugPosition, String comment) {}
