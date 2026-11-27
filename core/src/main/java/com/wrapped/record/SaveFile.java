package com.wrapped.record;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;

/** Memento caretaker: keeps the latest snapshot on disk without knowing what is inside it. */
public final class SaveFile {
    private final Path file;

    public SaveFile(Path file) {
        this.file = file;
    }

    /**
     * Writes the snapshot through a temporary file and a move, so a crash mid-write never leaves a half-written save.
     * Returns false (and keeps the old save) when the disk refuses: a failed save must never crash the game.
     */
    public boolean write(RunMemento memento) {
        try {
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, memento.toJson());
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** The saved snapshot, or empty when there is none or it cannot be read: a broken save starts a fresh run. */
    /** Forgets the saved journey; true when there was one to delete. A file that cannot be deleted reports false. */
    public boolean delete() {
        try {
            return Files.deleteIfExists(file);
        } catch (IOException e) {
            return false;
        }
    }

    public Optional<RunMemento> read() {
        if (!Files.isRegularFile(file)) return Optional.empty();
        try {
            return Optional.of(RunMemento.fromJson(Files.readString(file)));
        } catch (IOException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
