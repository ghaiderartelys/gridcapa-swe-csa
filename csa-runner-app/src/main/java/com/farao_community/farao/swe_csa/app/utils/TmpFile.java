package com.farao_community.farao.swe_csa.app.utils;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import javax.annotation.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TmpFile implements AutoCloseable {

    public static final Logger LOG = LoggerFactory.getLogger(TmpFile.class);

    protected static final DecimalFormat DEFAULT_SIZE_FORMATTER;

    static {
        DecimalFormat df = new DecimalFormat("#,###");
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setGroupingSeparator('.');
        df.setDecimalFormatSymbols(symbols);
        DEFAULT_SIZE_FORMATTER = df;
    }

    private final File tempFile;
    private final TmpDir tempDir;

    public TmpFile(TmpDir tempDir, @Nullable String nameInTempDir) throws IOException {
        this.tempDir = tempDir;
        this.tempFile = createTempFile(nameInTempDir);
        this.tempFile.deleteOnExit();
    }

    protected DecimalFormat getSizeFormatter() {
        return DEFAULT_SIZE_FORMATTER;
    }

    public TmpFile() throws IOException {
        this(null, null);
    }

    public String getFileExtension() {
        return ".tmp";
    }

    public File getTempFile() {
        return tempFile;
    }

    protected File createTempFile(String nameInTempDir) throws IOException {
        if (null != tempDir) {
            if (null != nameInTempDir) {
                return new File(tempDir.getTempDir().toAbsolutePath() + "/" + nameInTempDir);
            } else {
                return Files.createTempFile(tempDir.getTempDir(), "swe-csa-", getFileExtension())
                    .toFile();
            }
        }
        return Files.createTempFile("usy-swerao-", getFileExtension()).toFile();
    }

    @Override
    public String toString() {
        return tempFile.getAbsolutePath() + ". Size=" + getSize();
    }

    @Override
    public void close() {
        safeDelete(this.tempFile);
    }

    public void safeDelete(File f) {
        try {
            f.delete();
        } catch (Throwable e) {
           // ignore
        }
    }

    public InputStream readStream() {
        try {
            return new FileInputStream(tempFile);
        } catch (FileNotFoundException e) {
            throw new RuntimeException("Temp file not found", e);
        }
    }

    public OutputStream writeStream() {
        try {
            return new FileOutputStream(tempFile);
        } catch (FileNotFoundException e) {
            throw new RuntimeException("Temp file not found", e);
        }
    }

    public long getFileSize() {
        return tempFile.length();
    }

    public String getSize() {
        return getSizeFormatter().format(tempFile.length());
    }

}
