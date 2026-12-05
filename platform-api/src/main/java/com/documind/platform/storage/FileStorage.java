package com.documind.platform.storage;

import java.io.InputStream;

/** Stores file contents. A Cloud Storage implementation will be added for GCP. */
public interface FileStorage {

    void store(String path, InputStream content);

    void delete(String path);
}
