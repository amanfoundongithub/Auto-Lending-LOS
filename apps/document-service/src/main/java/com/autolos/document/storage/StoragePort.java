package com.autolos.document.storage;

import java.io.InputStream;

public interface StoragePort {
    String store(String storageKey, InputStream inputStream, long size, String contentType);
    byte[] retrieve(String storageKey);
}