package com.dtf.bot.printerra.orders.dto;
import java.util.UUID;
public record OrderFileResponse(UUID fileId, int fileIndex, String originalName, long sizeBytes,
                                PrintSizeResponse size, String downloadUrl) {}
