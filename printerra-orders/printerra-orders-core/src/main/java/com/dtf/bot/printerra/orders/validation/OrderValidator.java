package com.dtf.bot.printerra.orders.validation;

import com.dtf.bot.printerra.orders.dto.CreateOrderRequest;
import com.dtf.bot.printerra.orders.dto.SizeRequest;
import com.dtf.bot.printerra.orders.enums.*;
import com.dtf.bot.printerra.orders.exception.InvalidOrderException;
import com.dtf.bot.printerra.orders.mapper.PrintSizeMapper;
import com.dtf.bot.printerra.orders.model.FilePrintDetails;
import com.dtf.bot.printerra.orders.model.UploadPart;

import java.util.ArrayList;
import java.util.List;

public class OrderValidator {
    private final PrintSizeMapper sizes;
    private final int maxFiles;
    private final long maxFileBytes, maxTotalBytes;
    public OrderValidator(PrintSizeMapper sizes, int maxFiles, long maxFileBytes, long maxTotalBytes) {
        if (maxFiles < 2 || maxFiles > 100 || maxFileBytes <= 0 || maxTotalBytes < maxFileBytes)
            throw new IllegalArgumentException("Invalid upload limits");
        this.sizes = sizes; this.maxFiles = maxFiles; this.maxFileBytes = maxFileBytes; this.maxTotalBytes = maxTotalBytes;
    }
    public void validateId(int id) {
        if (id < 10000 || id > 99999) throw invalid("ID заказа должен состоять из 5 цифр");
    }
    /** Legacy callers that need only the encoded sizes. */
    public List<String> validateCreate(CreateOrderRequest r, List<UploadPart> files) {
        return validateCreateDetails(r,files).stream().map(FilePrintDetails::printSize).toList();
    }
    public List<FilePrintDetails> validateCreateDetails(CreateOrderRequest r, List<UploadPart> files) {
        if (r == null || r.orderId() == null || r.pickupPoint() == null || r.uploadMode() == null
                || r.fileCount() == null || files == null) throw invalid("Заполните все поля заказа");
        validateId(r.orderId()); normalizePhone(r.phone()); normalizeDescription(r.description());
        validateProduct(r.category(), r.productType(), r.productName());
        validatePayment(r.paymentStatus());
        int n = r.fileCount();
        if (n != files.size() || n < 1 || n > maxFiles) throw invalid("Количество файлов не совпадает с формой или превышен лимит");
        if (r.uploadMode() == UploadMode.MULTIPLE_IMAGES ? n < 2 : n != 1)
            throw invalid("Неверное количество для выбранного режима");
        long total = 0;
        for (UploadPart f : files) {
            if (f == null || f.source() == null || f.declaredBytes() <= 0 || f.declaredBytes() > maxFileBytes
                    || maxTotalBytes - total < f.declaredBytes()) throw invalid("Файл пустой или превышен лимит загрузки");
            total += f.declaredBytes();
        }
        // Legacy clients used an empty sizes list for a single non-image textile attachment.
        if (r.category() == OrderCategory.TEXTILE && r.uploadMode() == UploadMode.OTHER
                && (r.sizes() == null || r.sizes().isEmpty()))
            return List.of(new FilePrintDetails("NOT_APPLICABLE", MugPosition.NOT_APPLICABLE, ""));
        return validateFileDetails(r.category(), r.productType(), r.uploadMode(), n, r.sizes());
    }
    public static boolean isMug(ProductType type) {
        return type == ProductType.MUGS || type == ProductType.THERMAL_MUGS;
    }
    /** Independent category + mug rules; used when creating and updating existing attachments. */
    public static boolean printRulesChanged(OrderCategory oldCategory, ProductType oldType,
                                             OrderCategory newCategory, ProductType newType) {
        return oldCategory != newCategory || isMug(oldType) != isMug(newType);
    }
    public List<FilePrintDetails> validateFileDetails(OrderCategory category, ProductType type, UploadMode mode,
                                                      int n, List<SizeRequest> requests) {
        if (category == null || category == OrderCategory.UNSPECIFIED || type == null || type.category() != category)
            throw invalid("Выберите категорию заказа");
        if (requests == null || requests.size() != n) throw invalid("Укажите размер каждого файла");
        List<FilePrintDetails> encoded = new ArrayList<>();
        for (SizeRequest r : requests) {
            if (r == null || r.format() == null) throw invalid("Укажите размер каждого файла");
            String printSize;
            if (category == OrderCategory.SUBLIMATION) {
                if (r.format() != ImageSize.HEIGHT_MM) throw invalid("Укажите высоту изображения в мм");
                printSize = sizes.encode(r);
            } else if (mode == UploadMode.OTHER) {
                if (r.format() != ImageSize.NOT_APPLICABLE || r.widthMm() != null || r.heightMm() != null)
                    throw invalid("Для режима OTHER размер не указывается");
                printSize = "NOT_APPLICABLE";
            } else {
                if (r.format() == ImageSize.HEIGHT_MM || r.format() == ImageSize.NOT_APPLICABLE)
                    throw invalid("Выберите формат текстиля или свой размер");
                printSize = sizes.encode(r);
            }
            MugPosition position = r.mugPosition();
            if (isMug(type)) {
                if (position == null || !position.isActualPosition()) throw invalid("Выберите позицию изображения на кружке");
            } else {
                if (position != null && position != MugPosition.NOT_APPLICABLE)
                    throw invalid("Позиция доступна только для кружек");
                position = MugPosition.NOT_APPLICABLE;
            }
            String comment = r.comment() == null ? "" : r.comment().strip();
            if (comment.codePointCount(0, comment.length()) > 1000 || comment.indexOf(0) >= 0)
                throw invalid("Комментарий к файлу — до 1000 символов");
            encoded.add(new FilePrintDetails(printSize, position, comment));
        }
        return List.copyOf(encoded);
    }
    /** New and changed product details must identify a concrete category and its matching subtype. */
    public void validateProduct(OrderCategory category, ProductType type, String name) {
        if (category == null || category == OrderCategory.UNSPECIFIED)
            throw invalid("Выберите категорию заказа");
        if (type == null || type == ProductType.UNSPECIFIED || type.category() != category)
            throw invalid("Выберите тип товара, соответствующий категории");
        normalizeProductName(name);
    }
    public String normalizeProductName(String name) {
        if (name == null || name.isBlank() || name.codePointCount(0, name.length()) > 255 || name.indexOf(0) >= 0)
            throw invalid("Укажите название товара (до 255 символов)");
        return name.strip();
    }
    public void validatePayment(PaymentStatus status) {
        if (status == null || status == PaymentStatus.UNSPECIFIED)
            throw invalid("Выберите статус оплаты");
    }
    public String normalizePhone(String phone) {
        if (phone == null || phone.length() > 40 || !phone.matches("[+]?[0-9 ()-]+"))
            throw invalid("Некорректный номер телефона");
        String normalized = phone.replaceAll("[ ()-]", "");
        if (!normalized.matches("[+]?[0-9]{7,15}")) throw invalid("Номер должен содержать от 7 до 15 цифр");
        return normalized;
    }
    public String normalizeDescription(String text) {
        if (text == null || text.isBlank() || text.codePointCount(0, text.length()) > 4000 || text.indexOf(0) >= 0)
            throw invalid("Описание обязательно (до 4000 символов)");
        return text.strip();
    }
    public long maxFileBytes() { return maxFileBytes; }
    public long maxTotalBytes() { return maxTotalBytes; }
    public String safeOriginalName(String value) {
        String name = value == null ? "" : value.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}]", "").strip();
        if (name.isEmpty() || name.equals(".") || name.equals("..")) return "file.bin";
        if (name.codePointCount(0, name.length()) > 200) name = name.substring(0, name.offsetByCodePoints(0, 200));
        return name;
    }
    private InvalidOrderException invalid(String text) { return new InvalidOrderException(text); }
}
