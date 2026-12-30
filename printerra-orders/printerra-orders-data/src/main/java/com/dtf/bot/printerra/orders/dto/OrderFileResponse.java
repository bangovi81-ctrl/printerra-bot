package com.dtf.bot.printerra.orders.dto;

import com.dtf.bot.printerra.orders.enums.MugPosition;

import java.util.UUID;

public record OrderFileResponse(UUID fileId, int fileIndex, String originalName, long sizeBytes,
                                PrintSizeResponse size, String downloadUrl, MugPosition mugPosition, String comment) {
    public OrderFileResponse(UUID fileId, int fileIndex, String originalName, long sizeBytes,
                             PrintSizeResponse size, String downloadUrl) {
        this(fileId, fileIndex, originalName, sizeBytes, size, downloadUrl, MugPosition.UNSPECIFIED, "");
    }
}
