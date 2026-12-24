package com.dtf.bot.printerra.bot.keyboard;

import com.dtf.bot.printerra.enums.ImageSize;
import java.util.UUID;
import com.dtf.bot.printerra.enums.PickupPoint;

import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

import static com.dtf.bot.printerra.bot.keyboard.KeyboardSupport.*;

@Component
public class CreateOrderKeyboardFactory {

    public InlineKeyboardMarkup imageSizes(UUID imageUuid) {

        return keyboard(

                row(
                        sizeButton(ImageSize.A3, imageUuid),
                        sizeButton(ImageSize.A4, imageUuid)
                ),

                row(
                        sizeButton(ImageSize.A5, imageUuid),
                        sizeButton(ImageSize.A6, imageUuid)
                ),

                row(
                        sizeButton(ImageSize.CUSTOM, imageUuid)
                ),

                cancelRow()
        );
    }

    public InlineKeyboardMarkup attachmentModes() {
        return keyboard(
                row(button("Одиночный файл с изображением", "ATTACHMENT:SINGLE")),
                row(button("Множество файлов с изображениями", "ATTACHMENT:MULTIPLE")),
                row(button("Другое", "ATTACHMENT:OTHER")),
                cancelRow()
        );
    }

    public InlineKeyboardMarkup pickupPoints() {

        return keyboard(

                row(
                        button(
                                "Измаил",
                                "PICKUP:" + PickupPoint.IZMAIL.name()
                        ),

                        button(
                                "Мунчешты",
                                "PICKUP:" + PickupPoint.MUNCESTI.name()
                        )
                ),

                cancelRow()
        );
    }

    public InlineKeyboardMarkup confirmCreate(Integer orderId) {

        return keyboard(

                row(
                        button(
                                "✅ Подтвердить",
                                "CONFIRM_CREATE:" + orderId
                        )
                ),

                cancelRow()
        );
    }

    private InlineKeyboardButton sizeButton(ImageSize size, UUID imageUuid) {

        return button(
                size.getDisplayName(),
                "SIZE:" + size.name() + ":" + imageUuid
        );
    }
}