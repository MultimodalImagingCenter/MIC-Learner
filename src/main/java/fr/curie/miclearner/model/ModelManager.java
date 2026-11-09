package fr.curie.miclearner.model;

import ij.IJ;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class ModelManager {
    private final ModelRegistry registry;
    private final FileSystemManager fsManager;
    private final ModelDownloader downloader;
    private final Path baseModelsDir;

    public ModelManager(ModelRegistry registry, FileSystemManager fsManager, ModelDownloader downloader) {
        this.registry = registry;
        this.fsManager = fsManager;
        this.downloader = downloader;
        baseModelsDir = fsManager.getMicModelDirectory();
    }

    public ModelRegistry getRegistry() {
        return registry;
    }


    /**
     * Checks if a model is fully installed and all its files are present.
     */
    public boolean isModelComplete(String modelId) {
        return isModelComplete(modelId, true);
    }

    /**
     * Checks if all the files of a model are present.
     * @param verifyHashes also verify the SHA-256 of the files (slow for big files)
     */
    public boolean isModelComplete(String modelId, boolean verifyHashes) {
        ModelDefinition def = registry.getModel(modelId);
        if (def == null) return false;

        for (FileEntry entry : def.getFiles()) {
            if (FileEntry.ACTION_EXTRACT.equals(entry.getAction())) {
                // Check every file that is supposed to be extracted
                for (String relativeDestPath : entry.getExtractMap().values()) {
                    if (fileAbsentOrCorrupted(relativeDestPath, null)) return false;
                }
            } else {
                String expectedHash = verifyHashes ? entry.getSha256() : null;
                if (fileAbsentOrCorrupted(entry.getDestinationPath(), expectedHash)) return false;
            }
        }
        return true;
    }

    private boolean fileAbsentOrCorrupted(String relativeFilePath, String expectedHash) {
        if (!fsManager.fileExists(relativeFilePath)) return true;

        // If no hash is expected, just return true (it exists)
        if (expectedHash == null || expectedHash.isEmpty()) return false;

        try {
            String actualHash = HashUtils.calculateSHA256(fsManager.resolveDestination(relativeFilePath));
            return !actualHash.equalsIgnoreCase(expectedHash);
        } catch (IOException e) {
            // could not calculate hash
            return true;
        }
    }

    public void installModel(String modelId) throws IOException {
        installModel(modelId, DownloadListener.NONE);
    }

    /**
     * Downloads all the files of a model, reporting the progress to {@code listener}.
     * @return the names of the files that could not be downloaded (empty if all succeeded)
     * @throws InterruptedIOException if the downloading thread was interrupted (download cancelled)
     */
    public List<String> installModel(String modelId, DownloadListener listener) throws IOException {
        ModelDefinition def = registry.getModel(modelId);
        if (def == null) {
            throw new IllegalArgumentException("Unknown model ID: " + modelId);
        }

        List<String> failedFiles = new ArrayList<>();
        List<FileEntry> entries = def.getFiles();
        for (int i = 0; i < entries.size(); i++) {
            FileEntry entry = entries.get(i);
            String fileName = String.valueOf(Paths.get(entry.getDestinationPath()).getFileName());
            listener.fileStarted(fileName, i, entries.size());
            try {

                Path target = fsManager.resolveDestination(entry.getDestinationPath());
                fsManager.ensureParentDirectoriesExist(target);
                downloader.processEntry(entry, baseModelsDir, listener);
                ij.IJ.log("      " + fileName + " successfully downloaded");

            } catch (InterruptedIOException e) {
                ij.IJ.log("      Download of " + modelId + " cancelled");
                throw e;
            } catch (IOException | RuntimeException e) {

                ij.IJ.log("      Failed to process " + fileName + ": " + e.getMessage());
                failedFiles.add(fileName);
            }
        }
        return failedFiles;
    }
}