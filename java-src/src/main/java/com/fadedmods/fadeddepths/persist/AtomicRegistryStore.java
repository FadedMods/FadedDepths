package com.fadedmods.fadeddepths.persist;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

public final class AtomicRegistryStore {
    private final Path file;

    public AtomicRegistryStore(Path file) {
        this.file = file;
    }

    public Path file() {
        return file;
    }

    public boolean exists() {
        return Files.isRegularFile(file);
    }

    public DepthsRegistry load() {
        try {
            byte[] data = Files.readAllBytes(file);
            return DepthsRegistry.fromBytes(data);
        } catch (IOException failure) {
            throw new IllegalStateException("failed to load " + file, failure);
        }
    }

    public void save(DepthsRegistry registry) {
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName().toString() + ".tmp");
            Files.write(temp, registry.toBytes(), StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicUnsupported) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException failure) {
            throw new IllegalStateException("failed to save " + file, failure);
        }
    }
}
