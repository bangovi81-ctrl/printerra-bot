package repository;

import model.AccessSettings;

import java.util.function.Supplier;

public interface AccessSettingsPort {
    AccessSettings loadOrInitialize(Supplier<AccessSettings> initial);
    void save(AccessSettings settings);
}
