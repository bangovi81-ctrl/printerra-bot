package com.dtf.bot.printerra.orders.mapper;

import com.dtf.bot.printerra.orders.dto.PrintSizeResponse;
import com.dtf.bot.printerra.orders.dto.SizeRequest;
import com.dtf.bot.printerra.orders.enums.ImageSize;
import com.dtf.bot.printerra.orders.exception.InvalidOrderException;

public class PrintSizeMapper {
    private static final int MAX_MM = 1000000;

    public String encode(SizeRequest request) {
        if (request == null || request.format() == null || request.format() == ImageSize.NOT_APPLICABLE)
            throw new InvalidOrderException("Укажите размер каждого файла");
        if (request.format() == ImageSize.HEIGHT_MM) {
            Integer height = request.heightMm();
            if (request.widthMm() != null || height == null || height <= 0 || height > MAX_MM)
                throw new InvalidOrderException("Укажите высоту изображения в мм");
            return "HEIGHT:" + height;
        }
        if (request.format() == ImageSize.CUSTOM) {
            Integer w = request.widthMm(), h = request.heightMm();
            if (w == null || h == null || w <= 0 || h <= 0 || w > MAX_MM || h > MAX_MM)
                throw new InvalidOrderException("Введите положительные ширину и длину в мм");
            return "CUSTOM:" + w + "x" + h;
        }
        var standard = decode(request.format().name());
        if ((request.widthMm() != null && !request.widthMm().equals(standard.widthMm()))
                || (request.heightMm() != null && !request.heightMm().equals(standard.heightMm())))
            throw new InvalidOrderException("Размеры не соответствуют формату");
        return request.format().name();
    }

    public PrintSizeResponse decode(String stored) {
        if (stored.startsWith("CUSTOM:")) {
            String[] dimensions = stored.substring(7).split("x");
            int w = Integer.parseInt(dimensions[0]), h = Integer.parseInt(dimensions[1]);
            return new PrintSizeResponse(ImageSize.CUSTOM, w, h, w + " × " + h + " мм");
        }
        if (stored.startsWith("HEIGHT:")) {
            int height = Integer.parseInt(stored.substring(7));
            return new PrintSizeResponse(ImageSize.HEIGHT_MM, null, height, "Высота: " + height + " мм");
        }
        ImageSize format = ImageSize.valueOf(stored);
        return switch (format) {
            case A3 -> new PrintSizeResponse(format, 297, 420, "A3");
            case A4 -> new PrintSizeResponse(format, 210, 297, "A4");
            case A5 -> new PrintSizeResponse(format, 148, 210, "A5");
            case A6 -> new PrintSizeResponse(format, 105, 148, "A6");
            case NOT_APPLICABLE -> new PrintSizeResponse(format, null, null, "Не требуется");
            case CUSTOM, HEIGHT_MM -> throw new IllegalArgumentException("Missing dimensions");
        };
    }
}
