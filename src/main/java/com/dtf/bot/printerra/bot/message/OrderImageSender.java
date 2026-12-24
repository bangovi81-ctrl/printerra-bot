package com.dtf.bot.printerra.bot.message;

import com.dtf.bot.printerra.entity.Order;
import com.dtf.bot.printerra.entity.OrderImage;
import com.dtf.bot.printerra.exception.FileStorageException;
import com.dtf.bot.printerra.service.FileStorageService;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.send.SendDocument;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

/** Отправляет оригинальные изображения заказа документами Telegram. */
@Component
public class OrderImageSender {

    private final FileStorageService fileStorageService;
    private final TelegramClient telegramClient;
    private final MessageSender sender;

    public OrderImageSender(
            FileStorageService fileStorageService,
            TelegramClient telegramClient,
            MessageSender sender
    ) {
        this.fileStorageService = fileStorageService;
        this.telegramClient = telegramClient;
        this.sender = sender;
    }

    public void sendOrderImages(Long chatId, Order order) {

        int index = 1;

        for (OrderImage image : order.getImages()) {

            try {

                java.io.File file = fileStorageService
                        .getFile(image.getFilePath())
                        .toFile();

                SendDocument document = SendDocument.builder()
                        .chatId(chatId.toString())
                        .document(new InputFile(file))
                        .caption(
                                "Изображение №" + index
                                        + " — "
                                        + image.getSizeType().getDisplayName()
                        )
                        .build();

                telegramClient.execute(document);

            } catch (TelegramApiException
                     | FileStorageException e) {

                sender.send(chatId,
                        "Не удалось отправить изображение №" + index,
                        null);
            }

            index++;
        }
    }
}
