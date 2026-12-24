package com.dtf.bot.printerra.service;

import com.dtf.bot.printerra.config.FileStorageConfig;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.LinkOption;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

import com.dtf.bot.printerra.exception.FileStorageException;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileStorageService {
    private final FileStorageConfig config;

    // Инициализация хранилища
    @PostConstruct
    public void init() {

        try {

            Files.createDirectories(config.getRootPath());

            checkSymbolicLinks(config.getTempPath());
            checkSymbolicLinks(config.getOrdersPath());

            Files.createDirectories(config.getTempPath());
            Files.createDirectories(config.getOrdersPath());

        } catch (IOException e) {
            throw new FileStorageException(
                    "Не удалось создать файловое хранилище", e
            );
        }
    }

    // Сохранение временного изображения
    public String saveTempFile(
            InputStream input,
            UUID imageUuid, String originalFilename) {

        if (input == null || imageUuid == null) {
            throw new FileStorageException(
                    "Некорректные данные файла"
            );
        }

        Path staging = null;

        try {

            checkSymbolicLinks(config.getTempPath());

            staging = Files.createTempFile(
                    config.getTempPath(), "upload-", ".part"
            );

            writeWithLimit(input, staging);

            String extension = safeExtension(originalFilename);

            String relativePath =
                    "temp/" + imageUuid + "." + extension;

            Path target = resolvePath(relativePath);

            Files.move(staging, target);

            return relativePath;

        } catch (IOException e) {
            throw new FileStorageException(
                    "Не удалось сохранить файл", e
            );
        } finally {
            cleanup(staging);
        }
    }

    // Копирование изображения в директорию заказа
    public String copyToOrder(
            Integer orderId,
            String tempFilePath) {

        if (orderId == null
                || orderId < 10000
                || orderId > 99999) {

            throw new FileStorageException(
                    "Некорректный ID заказа"
            );
        }

        Path source = getFile(tempFilePath);

        if (!source.getParent().equals(config.getTempPath())) {
            throw new FileStorageException(
                    "Файл должен находиться во временном хранилище"
            );
        }

        String relativePath = "orders/"
                + orderId + "/" + source.getFileName();

        Path target = resolvePath(relativePath);

        Path staging = null;

        try {

            Files.createDirectories(target.getParent());

            staging = Files.createTempFile(
                    target.getParent(), "copy-", ".part"
            );

            Files.copy(
                    source,
                    staging,
                    StandardCopyOption.REPLACE_EXISTING
            );

            Files.move(staging, target);

            return relativePath;

        } catch (IOException e) {
            throw new FileStorageException(
                    "Не удалось сохранить файл заказа", e
            );
        } finally {
            cleanup(staging);
        }
    }

    // Получение файла
    public Path getFile(String filePath) {

        Path path = resolvePath(filePath);

        if (!Files.isRegularFile(
                path, LinkOption.NOFOLLOW_LINKS)) {

            throw new FileStorageException(
                    "Файл не найден: " + filePath
            );
        }

        return path;
    }

    // Проверка существования файла
    public boolean exists(String filePath) {

        return Files.isRegularFile(
                resolvePath(filePath),
                LinkOption.NOFOLLOW_LINKS
        );
    }

    // Удаление файла
    public void deleteFile(String filePath) {

        Path path = resolvePath(filePath);

        try {

            if (Files.exists(path, LinkOption.NOFOLLOW_LINKS)
                    && !Files.isRegularFile(
                    path, LinkOption.NOFOLLOW_LINKS)) {

                throw new FileStorageException(
                        "Указанный путь не является файлом"
                );
            }

            Files.deleteIfExists(path);

        } catch (IOException e) {
            throw new FileStorageException(
                    "Не удалось удалить файл", e
            );
        }
    }

    // Запись файла с ограничением размера
    private void writeWithLimit(
            InputStream input,
            Path target) throws IOException {

        try (OutputStream output =
                     Files.newOutputStream(target)) {

            byte[] buffer = new byte[8192];
            long totalBytes = 0;
            int bytesRead;

            while ((bytesRead = input.read(buffer)) != -1) {

                totalBytes += bytesRead;

                if (totalBytes > config.getMaxFileSizeBytes()) {
                    throw new FileStorageException(
                            "Превышен допустимый размер файла"
                    );
                }

                output.write(buffer, 0, bytesRead);
            }

            if (totalBytes == 0) {
                throw new FileStorageException(
                        "Загруженный файл пустой"
                );
            }
        }
    }

    /** Имя документа сохраняется отдельно. Для пути используется только безопасное расширение. */
    public static String normalizeFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "file.bin";
        }
        String safe = filename.replace('\\', '/');
        safe = safe.substring(safe.lastIndexOf('/') + 1);
        safe = safe.codePoints()
                .filter(cp -> !Character.isISOControl(cp))
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString().strip();
        if (safe.isBlank() || safe.equals(".") || safe.equals("..")) {
            return "file.bin";
        }
        if (safe.length() > 255) {
            int end = Character.isHighSurrogate(safe.charAt(254)) ? 254 : 255;
            safe = safe.substring(0, end);
        }
        return safe;
    }

    private String safeExtension(String originalFilename) {
        String filename = normalizeFilename(originalFilename);
        int dot = filename.lastIndexOf('.');
        String ext = dot >= 0 ? filename.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
        return ext.matches("[a-z0-9]{1,16}") ? ext : "bin";
    }

    // Проверка и преобразование относительного пути
    private Path resolvePath(String filePath) {

        if (filePath == null || !filePath.matches(
                "(temp|orders/[1-9][0-9]{4})/"
                        + "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.[a-z0-9]{1,16}")) {

            throw new FileStorageException(
                    "Недопустимый путь к файлу"
            );
        }

        Path root = config.getRootPath();

        Path resolved = root.resolve(filePath).normalize();

        if (!resolved.startsWith(root)) {
            throw new FileStorageException(
                    "Запрещён выход за пределы хранилища"
            );
        }

        checkSymbolicLinks(resolved);

        return resolved;
    }

    // Проверка символических ссылок
    private void checkSymbolicLinks(Path path) {

        Path current = config.getRootPath();

        if (Files.isSymbolicLink(current)) {
            throw new FileStorageException(
                    "Недопустимая символическая ссылка"
            );
        }

        for (Path part : current.relativize(path)) {

            current = current.resolve(part);

            if (Files.isSymbolicLink(current)) {
                throw new FileStorageException(
                        "Недопустимая символическая ссылка"
                );
            }
        }
    }

    // Очистка промежуточного файла
    private void cleanup(Path path) {

        if (path == null) {
            return;
        }

        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("Не удалось удалить временный файл", e);
        }
    }
}
