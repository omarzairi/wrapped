package com.wrapped.record;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/** Memento caretaker: keeps the latest snapshot on disk without knowing what is inside it. */
public final class SaveFile {
    private final Path file;

    public SaveFile(Path file) {
        this.file = file;
    }

    public void write(RunMemento memento) {
        try {
            Files.writeString(file, memento.toJson());
        } catch (IOException e) {
            throw new UncheckedIOException("could not save to " + file, e);
        }
    }

    /** The saved snapshot, or empty when there is none or it cannot be read: a broken save starts a fresh run. */
    public Optional<RunMemento> read() {
        if (!Files.isRegularFile(file)) return Optional.empty();
        try {
            return Optional.of(RunMemento.fromJson(Files.readString(file)));
        } catch (IOException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
