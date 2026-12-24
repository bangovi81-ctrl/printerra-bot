package com.dtf.bot.printerra.bot.keyboard;

import com.dtf.bot.printerra.enums.OrderStatus;

import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

import static com.dtf.bot.printerra.bot.keyboard.KeyboardSupport.*;

@Component
public class EditOrderKeyboardFactory {

    public InlineKeyboardMarkup editFields() {

        return keyboard(

                row(
                        button("Номер телефона", "EDIT_FIELD:PHONE")
                ),

                row(
                        button("Пункт выдачи", "EDIT_FIELD:PICKUP_POINT")
                ),

                row(
                        button("Описание", "EDIT_FIELD:DESCRIPTION")
                ),

                row(
                        button("Статус", "EDIT_FIELD:STATUS")
                ),

                cancelRow()
        );
    }

    public InlineKeyboardMarkup editPickupPoints(Integer orderId) {

        return keyboard(

                row(
                        button(
                                "Измаил",
                                "EDIT_PICKUP:" + orderId + ":IZMAIL"
                        ),

                        button(
                                "Мунчешты",
                                "EDIT_PICKUP:" + orderId + ":MUNCESTI"
                        )
                ),

                cancelRow()
        );
    }

    public InlineKeyboardMarkup editStatuses(Integer orderId) {

        return keyboard(

                row(
                        statusButton(orderId, OrderStatus.OPEN)
                ),

                row(
                        statusButton(orderId, OrderStatus.IN_PROGRESS)
                ),

                row(
                        statusButton(orderId, OrderStatus.CLOSED)
                ),

                cancelRow()
        );
    }

    private InlineKeyboardButton statusButton(
            Integer orderId,
            OrderStatus status
    ) {

        return button(
                status.getDisplayName(),
                "EDIT_STATUS:" + orderId + ":" + status.name()
        );
    }
}