package com.dtf.bot.printerra.orders.dto;

/** Relative, short-lived download URL; not an access JWT. */
public record DownloadTicketResponse(String path, long expiresInSeconds) {}
