package adapter;

import enums.UserRole;
import exception.AccessStorageException;
import model.AccessSettings;
import org.jspecify.annotations.NonNull;
import repository.AccessSettingsPort;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * One Registration process owns this dedicated, persistent .env file.
 */
public final class EnvAccessSettingsAdapter implements AccessSettingsPort {
    private static final String ALLOWED = "TELEGRAM_ALLOWED_USER_IDS", EXECUTOR = "TELEGRAM_EXECUTOR_ID",
            EXECUTORS = "TELEGRAM_EXECUTOR_IDS", ADMINS = "TELEGRAM_ADMIN_IDS";
    private static final Set<String> KEYS = Set.of(ALLOWED, EXECUTOR, EXECUTORS, ADMINS);
    private final Path file;

    public EnvAccessSettingsAdapter(Path file) {
        this.file = file.toAbsolutePath().normalize();
    }

    @Override
    public AccessSettings loadOrInitialize(Supplier<AccessSettings> initial) {
        try {
            if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
                if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || Files.size(file) > 1_000_000)
                    throw new IOException("Unexpected access file");
                return parse(Files.readString(file, StandardCharsets.UTF_8));
            }
            // Do not silently replace an inaccessible or corrupt file with bootstrap values.
            if (!Files.notExists(file, LinkOption.NOFOLLOW_LINKS))
                throw new IOException("Access file cannot be inspected");
            AccessSettings settings = initial.get();
            save(settings);
            return settings;
        } catch (IOException | IllegalArgumentException e) {
            throw new AccessStorageException("Не удалось загрузить .env.users. Проверьте настройки доступа.", e);
        }
    }

    @Override
    public void save(AccessSettings settings) {
        Path temp = null;
        try {
            Files.createDirectories(file.getParent());
            if (Files.exists(file, LinkOption.NOFOLLOW_LINKS) && !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS))
                throw new IOException("Unexpected access file");
            try {
                temp = Files.createTempFile(file.getParent(), ".users-", ".tmp",
                        PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
            } catch (UnsupportedOperationException e) {
                temp = Files.createTempFile(file.getParent(), ".users-", ".tmp");
            }
            byte[] data = serialize(settings).getBytes(StandardCharsets.UTF_8);
            try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
                ByteBuffer buffer = ByteBuffer.wrap(data);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            // Atomic rename inside one Docker volume. Do not fall back to a partial write.
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            temp = null;
        } catch (IOException e) {
            throw new AccessStorageException("Не удалось сохранить .env.users", e);
        } finally {
            if (temp != null) try {
                Files.deleteIfExists(temp);
            } catch (IOException ignored) {
            }
        }
    }

    static String serialize(AccessSettings settings) {
        return String.join(System.lineSeparator(),
                "# Printerra access settings; managed by Registration",
                ALLOWED + "=" + ids(settings.roles().keySet()),
                EXECUTOR + "=" + Objects.toString(settings.defaultExecutorId(), ""),
                EXECUTORS + "=" + ids(settings.roles().entrySet().stream().filter(e -> e.getValue() == UserRole.EXECUTOR).map(Map.Entry::getKey).toList()),
                ADMINS + "=" + ids(settings.roles().entrySet().stream().filter(e -> e.getValue() == UserRole.ADMIN).map(Map.Entry::getKey).toList()), "");
    }

    private static String ids(Collection<Long> ids) {
        return ids.stream().sorted().map(String::valueOf).collect(Collectors.joining(","));
    }

    static AccessSettings parse(String text) {
        Map<String, String> values = createValues(text);
        Set<Long> allowed = parseIds(values.get(ALLOWED)), admins = parseIds(values.get(ADMINS)), executors = parseIds(values.get(EXECUTORS));
        Long executor = values.get(EXECUTOR).isEmpty() ? null : parseId(values.get(EXECUTOR));
        if (!allowed.containsAll(admins) || !allowed.containsAll(executors) || !Collections.disjoint(admins, executors))
            throw new IllegalArgumentException("Inconsistent roles");
        Map<Long, UserRole> roles = new HashMap<>();
        allowed.forEach(id -> roles.put(id, UserRole.USER));
        executors.forEach(id -> roles.put(id, UserRole.EXECUTOR));
        admins.forEach(id -> roles.put(id, UserRole.ADMIN));
        return new AccessSettings(roles, executor);
    }

    private static @NonNull Map<String, String> createValues(String text) {
        Map<String, String> values = new HashMap<>();
        for (String line : text.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
            int eq = trimmed.indexOf('=');
            if (eq < 1) throw new IllegalArgumentException("Malformed access setting");
            String key = trimmed.substring(0, eq).trim();
            if (!KEYS.contains(key) || values.putIfAbsent(key, trimmed.substring(eq + 1).trim()) != null)
                throw new IllegalArgumentException("Unexpected/duplicate access setting");
        }
        if (!values.keySet().equals(KEYS)) throw new IllegalArgumentException("Missing access settings");
        return values;
    }

    private static long parseId(String value) {
        if (!value.matches("[1-9][0-9]{0,15}")) throw new IllegalArgumentException("Invalid Telegram ID");
        long id = Long.parseLong(value);
        if (AccessSettings.validId(id)) throw new IllegalArgumentException("Invalid Telegram ID");
        return id;
    }

    private static Set<Long> parseIds(String value) {
        Set<Long> result = new HashSet<>();
        if (value.isEmpty()) return result;
        for (String part : value.split(",", -1))
            if (!result.add(parseId(part.trim()))) throw new IllegalArgumentException("Duplicate Telegram ID");
        return result;
    }
}
