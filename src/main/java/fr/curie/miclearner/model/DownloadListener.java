package fr.curie.miclearner.model;

/**
 * Receives the progress of a model installation. Called from the downloading thread.
 */
public interface DownloadListener {

    /** Listener that ignores every event */
    DownloadListener NONE = new DownloadListener() {};

    /**
     * A new file of the model starts downloading.
     * @param fileName name of the file
     * @param index    index of the file, starting at 0
     * @param total    number of files of the model
     */
    default void fileStarted(String fileName, int index, int total) {}

    /**
     * Bytes downloaded for the current file.
     * @param read  number of bytes already read
     * @param total size of the file, or -1 if unknown
     */
    default void bytesRead(long read, long total) {}
}