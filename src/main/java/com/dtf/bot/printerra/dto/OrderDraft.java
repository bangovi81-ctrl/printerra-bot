package com.dtf.bot.printerra.dto;

import com.dtf.bot.printerra.enums.AttachmentMode;
import com.dtf.bot.printerra.enums.OrderStatus;
import com.dtf.bot.printerra.enums.PickupPoint;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class OrderDraft {
    private Integer orderId;
    private String phoneNumber;
    private PickupPoint pickupPoint;
    private String description;
    private OrderStatus status = OrderStatus.OPEN;
    private List<ImageDraft> images = new ArrayList<>();

    private AttachmentMode attachmentMode;
    private int expectedFileCount;
    private OrderFileDraft otherFile;
    private ImageDraft currentImage;

    public void completeCurrentImage() {
        if (currentImage == null || !currentImage.isComplete()) {
            throw new IllegalStateException(
                    "Изображение заполнено не полностью"
            );
        }
        images.add(currentImage);
        currentImage = null;
    }
}
