package com.dtf.bot.printerra.orders.model;

import com.dtf.bot.printerra.orders.enums.MugPosition;

import java.util.UUID;

/** printSize is A3/A4/A5/A6, CUSTOM:widthxheight, HEIGHT:height, or NOT_APPLICABLE. */
public record OrderFile(UUID fileId, int orderId, int fileIndex, String storagePath,
                        String originalName, long sizeBytes, String printSize, MugPosition mugPosition, String comment) {
    public OrderFile(UUID fileId, int orderId, int fileIndex, String storagePath,
                     String originalName, long sizeBytes, String printSize) {
        this(fileId, orderId, fileIndex, storagePath, originalName, sizeBytes, printSize, MugPosition.UNSPECIFIED, "");
    }
}
