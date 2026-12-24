package com.dtf.bot.printerra.bot.message;

import com.dtf.bot.printerra.dto.ImageDraft;
import com.dtf.bot.printerra.dto.OrderDraft;
import com.dtf.bot.printerra.entity.Order;
import com.dtf.bot.printerra.mapper.OrderMapper;
import org.springframework.stereotype.Component;

/** Формирует текст черновика и сохраненного заказа. */
@Component
public class OrderMessageFormatter {

    private final OrderMapper orderMapper;

    public OrderMessageFormatter(OrderMapper orderMapper) {
        this.orderMapper = orderMapper;
    }

    public String formatDraft(OrderDraft draft) {

        StringBuilder text = new StringBuilder();

        text.append("Проверьте заказ №")
                .append(draft.getOrderId())
                .append("\n\n");

        text.append("Телефон: ")
                .append(draft.getPhoneNumber())
                .append("\n");

        text.append("Пункт выдачи: ")
                .append(draft.getPickupPoint().getDisplayName())
                .append("\n");

        text.append("Статус: ")
                .append(draft.getStatus().getDisplayName())
                .append("\n");

        text.append("Описание: ")
                .append(draft.getDescription())
                .append("\n\n");

        if (draft.getOtherFile() != null) {
            text.append("Файл: ").append(draft.getOtherFile().originalFilename())
                    .append("\nРазмер печати: не требуется\n");
            return text.toString();
        }

        text.append("Файлы с размером: ")
                .append(draft.getImages().size())
                .append("\n");

        int index = 1;

        for (ImageDraft image : draft.getImages()) {

            text.append(index++)
                    .append(". ")
                    .append(image.getOriginalFilename()).append(" — ")
                    .append(image.getSizeType().getDisplayName())
                    .append(" — ")
                    .append(image.getWidthMm().toPlainString())
                    .append(" × ")
                    .append(image.getHeightMm().toPlainString())
                    .append(" мм\n");
        }

        return text.toString();
    }

    public String formatOrder(Order order) {

        return formatDraft(orderMapper.toDraft(order))
                .replaceFirst("Проверьте заказ", "Заказ");
    }
}
