package com.dtf.bot.printerra.bot;

import com.dtf.bot.printerra.bot.keyboard.FindOrderKeyboardFactory;
import com.dtf.bot.printerra.bot.keyboard.MainMenuKeyboardFactory;
import com.dtf.bot.printerra.entity.Order;
import com.dtf.bot.printerra.enums.OrderStatus;
import com.dtf.bot.printerra.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderListHandler {
    private final OrderService orderService;
    private final TelegramClient telegramClient;
    private final FindOrderKeyboardFactory findOrderKeyboardFactory;
    private final MainMenuKeyboardFactory mainMenuKeyboardFactory;

    private static final int MAX_MESSAGE_LENGTH = 4000;

    public void sendOrders(
            Long chatId,
            String filter,
            int pageNumber
    ) {

        String filterName;

        switch (filter) {

            case "OPEN" -> filterName = "Открытые";

            case "IN_PROGRESS" -> filterName = "В процессе";

            case "CLOSED" -> filterName = "Закрытые";

            case "ALL" -> filterName = "Все заказы";

            default -> {

                try {

                    sendLongMessage(
                            chatId,
                            "Главное меню:",
                            mainMenuKeyboardFactory.mainMenu()
                    );

                } catch (TelegramApiException e) {

                    log.error(
                            "Не удалось открыть главное меню", e
                    );
                }

                return;
            }
        }

        OrderStatus status = "ALL".equals(filter)
                ? null
                : OrderStatus.valueOf(filter);

        Page<Order> orders = orderService.getOrdersPage(
                status,
                pageNumber
        );

        StringBuilder result = new StringBuilder();

        result.append(filterName)
                .append("\n\n")
                .append("Найдено заказов: ")
                .append(orders.getTotalElements())
                .append("\n");

        if (orders.isEmpty()) {

            result.append("\nЗаказы отсутствуют на этой странице.");

        } else {

            result.append("Страница: ")
                    .append(pageNumber + 1)
                    .append(" из ")
                    .append(orders.getTotalPages())
                    .append("\n\n");

            for (Order order : orders.getContent()) {

                result.append(formatOrder(order))
                        .append("\n--------------------\n\n");
            }
        }

        InlineKeyboardMarkup keyboard =
                findOrderKeyboardFactory.ordersMenu(
                        filter,
                        pageNumber,
                        orders.hasPrevious(),
                        orders.hasNext()
                );

        try {

            sendLongMessage(
                    chatId,
                    result.toString(),
                    keyboard
            );

        } catch (TelegramApiException e) {

            log.error("Не удалось отправить заказы", e);
        }
    }

    private String formatOrder(Order order) {

        String status = switch (order.getStatus()) {
            case OPEN -> "Открыто";
            case IN_PROGRESS -> "В процессе";
            case CLOSED -> "Закрыто";
        };

        String imageSizes = order.getOtherFile() != null
                ? "• " + order.getOtherFile().getOriginalFilename() + " — размер должен быть указан внутри файла или в описании"
                : order.getImages()
                .stream()
                .map(image ->
                        "• " + image.getOriginalFilename() + " — " + image.getSizeType()
                                + " (" + image.getWidthMm()
                                + " × " + image.getHeightMm()
                                + " мм)"
                )
                .collect(Collectors.joining("\n"));

        return """
            Заказ №%s
            Статус: %s
            Телефон: %s
            Описание: %s

            Вложения:
            %s
            """.formatted(
                order.getOrderId(),
                status,
                order.getPhoneNumber(),
                order.getDescription(),
                imageSizes
        );
    }

    private void sendLongMessage(
            Long chatId,
            String text,
            InlineKeyboardMarkup keyboard
    ) throws TelegramApiException {

        int start = 0;

        while (start < text.length()) {

            int end = getEnd(text,start);

            boolean lastMessage = end == text.length();

            telegramClient.execute(
                    SendMessage.builder()
                            .chatId(chatId.toString())
                            .text(text.substring(start, end))
                            .replyMarkup(
                                    lastMessage ? keyboard : null
                            )
                            .build()
            );

            start = end;
        }
    }

    private static int getEnd(String text, int start) {
        int end = Math.min(
                start + MAX_MESSAGE_LENGTH,
                text.length()
        );

        if (end < text.length()) {

            int lastNewLine =
                    text.lastIndexOf('\n', end - 1);

            if (lastNewLine > start) {
                end = lastNewLine + 1;
            }

            if (Character.isHighSurrogate(
                    text.charAt(end - 1))) {
                end--;
            }
        }
        return end;
    }
}
