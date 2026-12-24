package com.dtf.bot.printerra.dto;

import com.dtf.bot.printerra.enums.ImageSize;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
public class ImageDraft {
    private UUID imageUuid = UUID.randomUUID();
    private String filePath;
    private String originalFilename;
    private ImageSize sizeType;
    private BigDecimal widthMm;
    private BigDecimal heightMm;

    public boolean isComplete(){
        return filePath != null
                && !filePath.isBlank()
                && originalFilename != null
                && !originalFilename.isBlank()
                && sizeType != null
                && widthMm != null
                && widthMm.signum() > 0
                && heightMm != null
                && heightMm.signum() > 0;
    }

    public void applySize(ImageSize size) {

        if (size == null) {
            throw new IllegalArgumentException(
                    "Размер изображения не указан"
            );
        }

        this.sizeType = size;

        if (size == ImageSize.CUSTOM) {
            this.widthMm = null;
            this.heightMm = null;

        } else {
            this.widthMm = BigDecimal.valueOf(size.getWidthMm());
            this.heightMm = BigDecimal.valueOf(size.getHeightMm());
        }
    }
}
