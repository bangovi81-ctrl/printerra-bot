package com.dtf.bot.printerra.mapper;

import com.dtf.bot.printerra.dto.ImageDraft;
import com.dtf.bot.printerra.dto.OrderDraft;
import com.dtf.bot.printerra.entity.Order;
import com.dtf.bot.printerra.entity.OrderImage;
import org.springframework.stereotype.Component;

@Component
public class OrderMapper {

    public Order toEntity(OrderDraft draft) {

        Order order = new Order();

        order.setOrderId(draft.getOrderId());
        order.setPhoneNumber(draft.getPhoneNumber());
        order.setPickupPoint(draft.getPickupPoint());
        order.setDescription(draft.getDescription());
        order.setStatus(draft.getStatus());

        for (ImageDraft imageDraft : draft.getImages()) {
            order.addImage(toImageEntity(imageDraft));
        }

        return order;
    }

    public OrderImage toImageEntity(ImageDraft draft) {

        OrderImage image = new OrderImage();

        image.setImageUuid(draft.getImageUuid());
        image.setFilePath(draft.getFilePath());
        image.setSizeType(draft.getSizeType());
        image.setWidthMm(draft.getWidthMm());
        image.setHeightMm(draft.getHeightMm());

        return image;
    }

    public OrderDraft toDraft(Order order) {

        OrderDraft draft = new OrderDraft();

        draft.setOrderId(order.getOrderId());
        draft.setPhoneNumber(order.getPhoneNumber());
        draft.setPickupPoint(order.getPickupPoint());
        draft.setDescription(order.getDescription());
        draft.setStatus(order.getStatus());

        for (OrderImage image : order.getImages()) {
            draft.getImages().add(toImageDraft(image));
        }

        return draft;
    }

    public ImageDraft toImageDraft(OrderImage image) {

        ImageDraft draft = new ImageDraft();

        draft.setImageUuid(image.getImageUuid());
        draft.setFilePath(image.getFilePath());
        draft.setSizeType(image.getSizeType());
        draft.setWidthMm(image.getWidthMm());
        draft.setHeightMm(image.getHeightMm());

        return draft;
    }
}