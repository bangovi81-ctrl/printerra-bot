package com.dtf.bot.printerra.orders.dto;
import com.dtf.bot.printerra.orders.enums.ImageSize;
import com.dtf.bot.printerra.orders.enums.MugPosition;

public record SizeRequest(ImageSize format, Integer widthMm, Integer heightMm,
                          MugPosition mugPosition, String comment) {
    /** Compatibility for existing callers and test fixtures for textile. */
    public SizeRequest(ImageSize format, Integer widthMm, Integer heightMm) {
        this(format, widthMm, heightMm, null, null);
    }
}
