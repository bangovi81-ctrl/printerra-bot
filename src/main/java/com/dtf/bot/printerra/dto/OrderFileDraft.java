package com.dtf.bot.printerra.dto;

import java.util.UUID;

/** Файл заказа, для которого размер печати не выбирается. */
public record OrderFileDraft(UUID fileUuid, String filePath, String originalFilename) {
}
