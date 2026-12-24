package com.dtf.bot.printerra.bot.message;

import com.dtf.bot.printerra.exception.InvalidOrderException;
import org.telegram.telegrambots.meta.api.objects.message.Message;

import java.math.BigDecimal;

/** Общие правила разбора и проверки входящего текста. */
public final class MessageInputParser {

    private MessageInputParser() {
    }

    public static String requireText(Message message) {

        if (!message.hasText()
                || message.getText().isBlank()) {

            throw new InvalidOrderException(
                    "Необходимо ввести текст"
            );
        }

        return message.getText().trim();
    }

    public static Integer parseOrderId(Message message) {

        String text = requireText(message);

        if (!text.matches("[1-9][0-9]{4}")) {

            throw new InvalidOrderException(
                    "ID заказа должен состоять из пяти цифр"
            );
        }

        return Integer.valueOf(text);
    }

    public static BigDecimal parseDimension(Message message) {

        String text = requireText(message)
                .replace(',', '.');

        if (!text.matches("[0-9]+(\\.[0-9]{1,2})?")) {

            throw new InvalidOrderException(
                    "Введите размер в миллиметрах, "
                            + "например 250 или 150.5"
            );
        }

        return new BigDecimal(text);
    }
}
