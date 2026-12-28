package com.dtf.bot.printerra.orders.validation;
import com.dtf.bot.printerra.orders.dto.*;
import com.dtf.bot.printerra.orders.enums.*;
import com.dtf.bot.printerra.orders.exception.InvalidOrderException;
import com.dtf.bot.printerra.orders.mapper.PrintSizeMapper;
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
    public List<String> validateCreate(CreateOrderRequest r, List<UploadPart> files) {
        if (r == null || r.orderId() == null || r.pickupPoint() == null || r.uploadMode() == null
                || r.fileCount() == null || files == null) throw invalid("Заполните все поля заказа");
        validateId(r.orderId()); normalizePhone(r.phone()); normalizeDescription(r.description());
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
        if (r.uploadMode() == UploadMode.OTHER) {
            if (r.sizes() != null && !r.sizes().isEmpty()) throw invalid("Для режима OTHER размер не указывается");
            return List.of("NOT_APPLICABLE");
        }
        if (r.sizes() == null || r.sizes().size() != n) throw invalid("Укажите размер каждого файла");
        List<String> encoded = new ArrayList<>();
        for (SizeRequest size : r.sizes()) encoded.add(sizes.encode(size));
        return List.copyOf(encoded);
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
