package de.anashabib.lyricsync.catalog.adapter.out.storage;

import de.anashabib.lyricsync.catalog.application.port.out.MediaStoragePort;
import de.anashabib.lyricsync.catalog.application.port.out.exception.MediaStorageException;
import de.anashabib.lyricsync.catalog.domain.model.MediaKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** The default for development and tests; production uses R2 ({@code app.storage.type=r2}). */
@Component
@ConditionalOnProperty(name = "app.storage.type", havingValue = "local", matchIfMissing = true)
public class LocalFilesystemMediaStorageAdapter implements MediaStoragePort {

    private final Path storageRoot;

    public LocalFilesystemMediaStorageAdapter(@Value("${app.storage.audio-root}") String audioRoot) {
        this.storageRoot = Path.of(audioRoot).toAbsolutePath().normalize();
    }

    @Override
    public boolean store(MediaKey key, byte[] content) {
        Path target = pathOf(key);
        if (Files.exists(target)) {
            return false; // the key is the content hash, so the file is already there
        }
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, content);
            return true;
        } catch (IOException e) {
            throw new MediaStorageException("Failed to store file: " + key.value(), e);
        }
    }

    @Override
    public void delete(MediaKey key) {
        try {
            Files.deleteIfExists(pathOf(key));
        } catch (IOException e) {
            throw new MediaStorageException("Failed to delete file: " + key.value(), e);
        }
    }

    private Path pathOf(MediaKey key) {
        // the keys already refuse "..", this is a second lock on the same door
        Path target = storageRoot.resolve(key.value()).normalize();
        if (!target.startsWith(storageRoot)) {
            throw new MediaStorageException("Key points outside the storage root: " + key.value(), null);
        }
        return target;
    }
}
