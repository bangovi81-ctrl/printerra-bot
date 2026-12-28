package com.dtf.bot.printerra.orders.model;
import java.io.InputStream;
/** Caller owns and must close stream. */
public record DownloadFile(String originalName, long sizeBytes, InputStream stream) {}
