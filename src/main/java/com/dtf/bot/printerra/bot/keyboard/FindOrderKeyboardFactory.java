package com.dtf.bot.printerra.bot.keyboard;

import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;

import java.util.ArrayList;
import java.util.List;

import static com.dtf.bot.printerra.bot.keyboard.KeyboardSupport.*;

@Component
public class FindOrderKeyboardFactory {

    public InlineKeyboardMarkup ordersFilterMenu() {

        return keyboard(

                row(
                        button("Открытые заказы", "ORDERS:OPEN:0")
                ),

                row(
                        button("В процессе", "ORDERS:IN_PROGRESS:0")
                ),

                row(
                        button("Закрытые заказы", "ORDERS:CLOSED:0")
                ),

                row(
                        button("Все заказы", "ORDERS:ALL:0")
                ),

                row(
                        button("⬅ Назад", "ORDERS_BACK")
                ),

                row(
                        button("🏠 В главное меню", "ORDERS:MENU:0")
                )
        );
    }

    public InlineKeyboardMarkup ordersMenu(
            String filter,
            int page,
            boolean hasPrevious,
            boolean hasNext
    ) {

        List<InlineKeyboardRow> rows = new ArrayList<>();

        rows.add(
                row(
                        button("Все заказы", "ORDERS:ALL:0"),
                        button("Открытые", "ORDERS:OPEN:0")
                )
        );

        rows.add(
                row(
                        button("В процессе", "ORDERS:IN_PROGRESS:0"),
                        button("Закрытые", "ORDERS:CLOSED:0")
                )
        );

        rows.add(
                row(
                        button("Главное меню", "ORDERS_BACK")
                )
        );

        InlineKeyboardRow navigation = new InlineKeyboardRow();

        if (hasPrevious) {

            navigation.add(
                    button(
                            "⬅ Назад",
                            "ORDERS:" + filter + ":" + (page - 1)
                    )
            );
        }

        if (hasNext) {

            navigation.add(
                    button(
                            "Далее ➡",
                            "ORDERS:" + filter + ":" + (page + 1)
                    )
            );
        }

        if (!navigation.isEmpty()) {
            rows.add(navigation);
        }

        return keyboard(
                rows.toArray(InlineKeyboardRow[]::new)
        );
    }
}