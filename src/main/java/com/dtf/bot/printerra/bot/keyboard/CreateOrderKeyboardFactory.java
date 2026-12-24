package com.dtf.bot.printerra.bot.keyboard;

import com.dtf.bot.printerra.enums.ImageSize;
import com.dtf.bot.printerra.enums.PickupPoint;

import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

import static com.dtf.bot.printerra.bot.keyboard.KeyboardSupport.*;

@Component
public class CreateOrderKeyboardFactory {

    public InlineKeyboardMarkup imageSizes() {

        return keyboard(

                row(
                        sizeButton(ImageSize.A3),
                        sizeButton(ImageSize.A4)
                ),

                row(
                        sizeButton(ImageSize.A5),
                        sizeButton(ImageSize.A6)
                ),

                row(
                        sizeButton(ImageSize.CUSTOM)
                ),

                cancelRow()
        );
    }

    public InlineKeyboardMarkup moreImages() {

        return keyboard(

                row(
                        button("Да", "MORE:YES"),
                        button("Нет", "MORE:NO")
                ),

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

    private InlineKeyboardButton sizeButton(ImageSize size) {

        return button(
                size.getDisplayName(),
                "SIZE:" + size.name()
        );
    }
}