package com.dtf.bot.printerra.orders.spi;
import com.dtf.bot.printerra.orders.model.*;
import java.io.InputStream;
import java.util.UUID;
public interface FileStoragePort {
    StoredFile store(UUID fileId, UploadPart part, long maxBytes);
    InputStream open(String path, long expectedBytes);
    void delete(String path);
}
