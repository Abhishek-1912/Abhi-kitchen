package com.abhikitchen.integrations;

/** Where uploaded pictures are kept. Replace the implementation to move to a hosted storage service. */
public interface ImageStorage {

    /** Stores the file under {@code objectPath} and returns the address it is served from. */
    String store(String objectPath, byte[] content);
}
