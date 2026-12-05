package com.autolos.document.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class LocalStorageAdapter implements StoragePort {

    private final Path rootLocation;

    public LocalStorageAdapter(@Value("${storage.local.base-dir:./data/documents}") String baseDir) {
        this.rootLocation = Paths.get(baseDir);
        try {
            Files.createDirectories(this.rootLocation);
        } catch (IOException e) {
            throw new RuntimeException("Could not initialize local document storage directory", e);
        }
    }

    @Override
    public String store(String storageKey, InputStream inputStream, long size, String contentType) {
        try {
            Path destination = this.rootLocation.resolve(storageKey).normalize().toAbsolutePath();
            if (!destination.getParent().equals(this.rootLocation.toAbsolutePath())) {
                Files.createDirectories(destination.getParent());
            }
            Files.copy(inputStream, destination, StandardCopyOption.REPLACE_EXISTING);
            return destination.toString();
        } catch (IOException e) {
            throw new RuntimeException("Failed to store file with key: " + storageKey, e);
        }
    }

    @Override
    public byte[] retrieve(String storageKey) {
        try {
            Path file = this.rootLocation.resolve(storageKey).normalize().toAbsolutePath();
            return Files.readAllBytes(file);
        } catch (IOException e) {
            throw new RuntimeException("Could not read file: " + storageKey, e);
        }
    }
}