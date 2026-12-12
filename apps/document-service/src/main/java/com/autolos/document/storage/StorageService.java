package com.autolos.document.storage;

import java.io.InputStream;

public interface StorageService {
    String store(InputStream inputStream, long size, String contentType, String applicationId, String fileName);
    byte[] retrieve(String storageKey);
}
