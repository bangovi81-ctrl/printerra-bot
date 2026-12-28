package com.dtf.bot.printerra.orders.model;
import java.util.UUID;
/** printSize is A3/A4/A5/A6, CUSTOM:widthxheight, or NOT_APPLICABLE. */
public record OrderFile(UUID fileId, int orderId, int fileIndex, String storagePath,
                        String originalName, long sizeBytes, String printSize) {}
