package com.farao_community.farao.swe_csa.app.utils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class TmpDir implements AutoCloseable {

    private final Path tempDir;

    public TmpDir() throws IOException {
        this.tempDir = createTempDir();
        this.tempDir.toFile().deleteOnExit();
    }

    public Path getTempDir() {
        return tempDir;
    }

    protected String getTempDirPrefix() {
        return "swe-csa";
    }

    protected Path createTempDir() throws IOException {
        return Files.createTempDirectory(getTempDirPrefix());
    }

    @Override
    public String toString() {
        return tempDir.toString();
    }

    @Override
    public void close() {
        safeDeleteDir(this.tempDir);
    }

    public void safeDeleteDir(Path path) {
        if (Files.exists(path)) {
            try {
                Files.walk(path).sorted((a, b) -> b.compareTo(a)).forEach(p -> safeDelete(p.toFile()));
            } catch (IOException e) {
                // ignore
            }
        }
    }

    public void safeDelete(File f) {
        try {
            f.delete();
        } catch (Throwable e) {
            // ignore
        }
    }
}
