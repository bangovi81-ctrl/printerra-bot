package com.dtf.bot.printerra.orders.model;
import java.io.IOException;
import java.io.InputStream;
public record UploadPart(String originalName, long declaredBytes, InputSource source) {
    @FunctionalInterface
    public interface InputSource { InputStream open() throws IOException; }
}
