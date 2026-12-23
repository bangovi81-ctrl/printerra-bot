package com.dtf.bot.printerra.bot;

import com.dtf.bot.printerra.enums.ImageSize;
import com.dtf.bot.printerra.enums.OrderStatus;
import com.dtf.bot.printerra.enums.PickupPoint;
import org.springframework.stereotype.Component;

import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;

import java.util.ArrayList;
import java.util.List;

@Component
public class KeyboardFactory {

    // Главное CRUD-меню
    public InlineKeyboardMarkup mainMenu() {

        return keyboard(

                row(
                        button("➕ Создать заказ", "CREATE")
                ),

                row(
                        button("🔍 Найти заказ", "READ")
                ),
                row(
                        button("📋 Вывести заказы", "ORDERS_MENU")
                ),
                row(
                        button("✏️ Редактировать", "UPDATE"),
                        button("🗑 Удалить", "DELETE")
                )
        );
    }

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

    // Выбор размера изображения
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

    // Добавление ещё одного изображения
    public InlineKeyboardMarkup moreImages() {

        return keyboard(

                row(
                        button("Да", "MORE:YES"),
                        button("Нет", "MORE:NO")
                ),

                cancelRow()
        );
    }

    // Выбор пункта выдачи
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

    // Подтверждение создания заказа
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

    // Подтверждение удаления заказа
    public InlineKeyboardMarkup confirmDelete(Integer orderId) {

        return keyboard(

                row(
                        button(
                                "🗑 Подтвердить удаление",
                                "CONFIRM_DELETE:" + orderId
                        )
                ),

                cancelRow()
        );
    }

    // Выбор поля для редактирования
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

    // Редактирование пункта выдачи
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

    // Редактирование статуса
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

    // Клавиатура только с кнопкой отмены
    public InlineKeyboardMarkup cancelOnly() {

        return keyboard(cancelRow());
    }

    // Вспомогательный метод создания кнопки
    private InlineKeyboardButton button(
            String text, String callbackData) {

        return InlineKeyboardButton.builder()
                .text(text)
                .callbackData(callbackData)
                .build();
    }

    // Создание строки кнопок
    private InlineKeyboardRow row(
            InlineKeyboardButton... buttons) {

        return new InlineKeyboardRow(buttons);
    }

    // Создание клавиатуры
    private InlineKeyboardMarkup keyboard(
            InlineKeyboardRow... rows) {

        var builder = InlineKeyboardMarkup.builder();

        for (InlineKeyboardRow row : rows) {
            builder.keyboardRow(row);
        }

        return builder.build();
    }

    // Создание кнопки отмены
    private InlineKeyboardRow cancelRow() {

        return row(
                button("❌ Отменить", "CANCEL")
        );
    }

    // Создание кнопки формата изображения
    private InlineKeyboardButton sizeButton(ImageSize size) {

        return button(
                size.getDisplayName(),
                "SIZE:" + size.name()
        );
    }

    // Создание кнопки статуса заказа
    private InlineKeyboardButton statusButton(
            Integer orderId, OrderStatus status) {

        return button(

                status.getDisplayName(),

                "EDIT_STATUS:" + orderId + ":" + status.name()
        );
    }

    public InlineKeyboardMarkup ordersMenu(
            String filter,
            int page,
            boolean hasPrevious,
            boolean hasNext
    ) {

        List<InlineKeyboardRow> rows = new ArrayList<>();

        InlineKeyboardRow firstRow = new InlineKeyboardRow();

        firstRow.add(orderListButton(
                "Все заказы", "ORDERS:ALL:0"));

        firstRow.add(orderListButton(
                "Открытые", "ORDERS:OPEN:0"));

        rows.add(firstRow);

        InlineKeyboardRow secondRow = new InlineKeyboardRow();

        secondRow.add(orderListButton(
                "В процессе", "ORDERS:IN_PROGRESS:0"));

        secondRow.add(orderListButton(
                "Закрытые", "ORDERS:CLOSED:0"));

        rows.add(secondRow);

        InlineKeyboardRow thirdRow = new InlineKeyboardRow();

        thirdRow.add(orderListButton(
                "Главное меню", "ORDERS_BACK"
        ));

        rows.add(thirdRow);

        InlineKeyboardRow navigation = new InlineKeyboardRow();

        if (hasPrevious) {
            navigation.add(orderListButton(
                    "⬅ Назад",
                    "ORDERS:" + filter + ":" + (page - 1)
            ));
        }

        if (hasNext) {
            navigation.add(orderListButton(
                    "Далее ➡",
                    "ORDERS:" + filter + ":" + (page + 1)
            ));
        }

        if (!navigation.isEmpty()) {
            rows.add(navigation);
        }

        return InlineKeyboardMarkup.builder()
                .keyboard(rows)
                .build();
    }

    private InlineKeyboardButton orderListButton(
            String text,
            String callbackData
    ) {
        return InlineKeyboardButton.builder()
                .text(text)
                .callbackData(callbackData)
                .build();
    }
}