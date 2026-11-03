package fr.curie.miclearner.model;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.URL;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.*;
import java.nio.file.StandardCopyOption;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class ModelDownloader {
    public ModelDownloader() {}

    public void processEntry(FileEntry entry, Path micModelsFolder) throws IOException {
        processEntry(entry, micModelsFolder, DownloadListener.NONE);
    }

    public void processEntry(FileEntry entry, Path micModelsFolder, DownloadListener listener) throws IOException {
        if (FileEntry.ACTION_EXTRACT.equals(entry.getAction())) {
            downloadAndExtract(entry, micModelsFolder, listener);
        } else {
            // Standard DOWNLOAD
            Path target = micModelsFolder.resolve(entry.getDestinationPath());
            downloadFile(entry.getSourceUrl(), target, listener);
        }
    }

    /**
     * Downloads {@code sourceUrl} to a temporary file next to {@code target}, then moves it to {@code target},
     * so that an interrupted download never leaves a partial file at the destination.
     */
    private void downloadFile(String sourceUrl, Path target, DownloadListener listener) throws IOException {
        Path temp = Files.createTempFile(target.getParent(), target.getFileName().toString(), ".part");
        try {
            URLConnection connection = new URL(sourceUrl).openConnection();
            long total = connection.getContentLengthLong();
            try (InputStream in = connection.getInputStream();
                 OutputStream out = Files.newOutputStream(temp)) {
                copy(in, out, total, listener);
            }
            moveReplacing(temp, target);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /** Copies {@code in} to {@code out}, reporting progress and stopping if the thread is interrupted. */
    private void copy(InputStream in, OutputStream out, long total, DownloadListener listener) throws IOException {
        byte[] buffer = new byte[64 * 1024];
        long read = 0;
        int n;
        while ((n = in.read(buffer)) != -1) {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException("Download cancelled");
            out.write(buffer, 0, n);
            read += n;
            listener.bytesRead(read, total);
        }
    }

    private void moveReplacing(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            // atomic move not supported by the file system
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void downloadAndExtract(FileEntry entry, Path micModelsFolder, DownloadListener listener) throws IOException {
        // download to temporary file
        Path tempZip = Files.createTempFile("model_download_", ".zip");
        try {
            URLConnection connection = new URL(entry.getSourceUrl()).openConnection();
            long total = connection.getContentLengthLong();
            try (InputStream in = connection.getInputStream();
                 OutputStream out = Files.newOutputStream(tempZip)) {
                copy(in, out, total, listener);
            }

            // open Zip and extract only requested files
            try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(tempZip.toFile().toPath()))) {
                ZipEntry zipEntry = zis.getNextEntry();

                while (zipEntry != null) {

                    // check if this file in the zip is in our extractMap
                    if (entry.getExtractMap().containsKey(zipEntry.getName())) {
                        String relativeTarget = entry.getExtractMap().get(zipEntry.getName());
                        Path targetPath = micModelsFolder.resolve(relativeTarget);

                        Files.createDirectories(targetPath.getParent());
                        // extract next to the target first, as for downloads
                        Path temp = Files.createTempFile(targetPath.getParent(), targetPath.getFileName().toString(), ".part");
                        try {
                            Files.copy(zis, temp, StandardCopyOption.REPLACE_EXISTING);
                            moveReplacing(temp, targetPath);
                        } finally {
                            Files.deleteIfExists(temp);
                        }
                    }
                    zipEntry = zis.getNextEntry();
                }
            }
        } finally {
            Files.deleteIfExists(tempZip);
        }
    }
}