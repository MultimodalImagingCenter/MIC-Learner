package fr.curie.miclearner.panel;

import fr.curie.miclearner.UiScale;
import fr.curie.miclearner.model.DownloadListener;
import fr.curie.miclearner.model.ModelCatalog;
import fr.curie.miclearner.model.ModelDefinition;
import fr.curie.miclearner.model.ModelManager;
import fr.curie.miclearner.structure.StructureManager;
import ij.IJ;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CancellationException;

/**
 * Modal dialog downloading a model, with a progress bar and a cancel button.
 * Used by MicLearner (to download an example model) and by the "Download models" plugin.
 * Error messages are shown to the user by the dialog itself.
 */
public class ModelDownloadDialog extends JDialog {

    /** Result of a download, as seen by the caller */
    public enum Result { SUCCESS, FAILED, CANCELLED }

    private enum Status { SUCCESS, FAILED, CORRUPTED, NO_MODELS_LIST, NOT_LISTED }

    /** Result of the background download */
    private static class Outcome {
        final Status status;
        final List<String> failedFiles;

        Outcome(Status status, List<String> failedFiles) {
            this.status = status;
            this.failedFiles = failedFiles;
        }
    }

    /** id of the example, or of the model in the models list if {@code isExample} is false */
    private final String id;
    private final boolean isExample;
    private final String modelName;
    private final StructureManager uiStructure;

    private final JLabel fileLabel = new JLabel(" ");
    private final JProgressBar progressBar = new JProgressBar(0, 1000);
    private SwingWorker<Outcome, Void> worker;
    private Result result = Result.CANCELLED;

    private ModelDownloadDialog(Window owner, String id, boolean isExample, String modelName, StructureManager uiStructure) {
        super(owner, uiStructure.getString("download.progress.title", "Downloading model"), ModalityType.APPLICATION_MODAL);
        this.id = id;
        this.isExample = isExample;
        this.modelName = modelName;
        this.uiStructure = uiStructure;
        initUI();
    }

    /**
     * Downloads the model that installs the example {@code exampleId}, showing the progress in a modal dialog.
     * Must be called from the Swing event thread; returns when the download is finished or cancelled.
     * @param modelName name of the model shown to the user
     * @return true if the model was downloaded and its files are valid
     */
    public static boolean download(Component parent, String exampleId, String modelName, StructureManager uiStructure) {
        return show(parent, exampleId, true, modelName, uiStructure) == Result.SUCCESS;
    }

    /**
     * Downloads the model {@code modelId} of the models list, showing the progress in a modal dialog.
     * Must be called from the Swing event thread; returns when the download is finished or cancelled.
     * @param parent component the dialog is centered on, or null
     * @param modelName name of the model shown to the user
     */
    public static Result downloadModel(Component parent, String modelId, String modelName, StructureManager uiStructure) {
        return show(parent, modelId, false, modelName, uiStructure);
    }

    private static Result show(Component parent, String id, boolean isExample, String modelName, StructureManager uiStructure) {
        Window owner = parent == null ? null
                : parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        ModelDownloadDialog dialog = new ModelDownloadDialog(owner, id, isExample, modelName, uiStructure);
        dialog.startDownload();
        dialog.setVisible(true); // blocks until the dialog is closed
        return dialog.result;
    }

    private void initUI() {
        JPanel panel = new JPanel(new MigLayout("insets 15, wrap 1, fillx", "[" + UiScale.scaled(400) + "!]"));
        panel.add(new JLabel(modelName), "growx");
        panel.add(fileLabel, "growx");
        panel.add(progressBar, "growx");

        JButton cancelButton = new JButton(uiStructure.getString("download.cancel.button", "Cancel"));
        cancelButton.addActionListener(e -> cancel());
        panel.add(cancelButton, "align right");

        setContentPane(panel);
        UiScale.rescaleFonts(panel);

        // closing the dialog cancels the download
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cancel();
            }
        });

        pack();
        setLocationRelativeTo(getOwner());
    }

    private void cancel() {
        // interrupts the download thread, which stops and removes the partial file
        if (worker != null) worker.cancel(true);
        dispose();
    }

    private void startDownload() {
        progressBar.setIndeterminate(true);
        fileLabel.setText(uiStructure.getString("download.progress.list.text", "Fetching the models list..."));

        worker = new SwingWorker<Outcome, Void>() {
            @Override
            protected Outcome doInBackground() throws Exception {
                ModelManager manager = ModelCatalog.getInstance().getManager();
                if (manager == null) return new Outcome(Status.NO_MODELS_LIST, Collections.emptyList());
                // an example may be installed by a model shared with other examples
                ModelDefinition model = isExample ? manager.getRegistry().findModelForExample(id)
                        : manager.getRegistry().getModel(id);
                if (model == null) {
                    return new Outcome(Status.NOT_LISTED, Collections.emptyList());
                }
                String modelId = model.getId();

                IJ.log("Downloading model: " + modelId + (modelId.equals(id) ? "" : " (for example " + id + ")"));
                List<String> failedFiles = manager.installModel(modelId, new ProgressListener());
                if (!failedFiles.isEmpty()) return new Outcome(Status.FAILED, failedFiles);
                // verify the checksums of the downloaded files
                SwingUtilities.invokeLater(() -> {
                    progressBar.setIndeterminate(true);
                    fileLabel.setText(uiStructure.getString("download.progress.check.text", "Checking the files..."));
                });
                if (!manager.isModelComplete(modelId)) return new Outcome(Status.CORRUPTED, Collections.emptyList());
                IJ.log("Model " + modelId + " installed successfully.");
                return new Outcome(Status.SUCCESS, Collections.emptyList());
            }

            @Override
            protected void done() {
                if (isCancelled()) return; // the dialog is already closed
                dispose();
                Outcome outcome;
                try {
                    outcome = get();
                } catch (CancellationException e) {
                    return;
                } catch (Exception e) {
                    IJ.log("Download of " + id + " failed: " + e.getCause());
                    outcome = new Outcome(Status.FAILED, Collections.emptyList());
                }
                result = outcome.status == Status.SUCCESS ? Result.SUCCESS : Result.FAILED;
                if (result != Result.SUCCESS) showError(outcome);
            }
        };
        worker.execute();
    }

    private void showError(Outcome outcome) {
        String message;
        switch (outcome.status) {
            case NO_MODELS_LIST:
                message = format(uiStructure.getString("download.unavailable.text",
                        "The model \"{0}\" cannot be downloaded automatically:\n{1}"), modelName,
                        uiStructure.getString("download.noList.text",
                                "the models list could not be downloaded (check your internet connection)."));
                break;
            case NOT_LISTED:
                message = format(uiStructure.getString("download.unavailable.text",
                        "The model \"{0}\" cannot be downloaded automatically:\n{1}"), modelName,
                        uiStructure.getString("download.notListed.text", "it is not part of the models list."));
                break;
            case CORRUPTED:
                message = format(uiStructure.getString("download.corrupted.text",
                        "The files of the model \"{0}\" were downloaded, but some of them are corrupted (wrong checksum).\nPlease try again."),
                        modelName);
                break;
            default:
                message = format(uiStructure.getString("download.failed.text",
                        "The model \"{0}\" could not be fully downloaded.\nFailed files: {1}\nSee the Log window for details."),
                        modelName, String.join(", ", outcome.failedFiles));
        }
        JOptionPane.showMessageDialog(getOwner(), message,
                uiStructure.getString("download.confirm.title", "Download model"), JOptionPane.ERROR_MESSAGE);
    }

    /** Replaces {0}, {1}... by the arguments (MessageFormat would require doubling the apostrophes) */
    static String format(String text, Object... args) {
        for (int i = 0; i < args.length; i++) text = text.replace("{" + i + "}", String.valueOf(args[i]));
        return text;
    }

    /** Updates the dialog from the download thread */
    private class ProgressListener implements DownloadListener {
        private int fileIndex;
        private int fileCount;
        private String fileName;

        @Override
        public void fileStarted(String fileName, int index, int total) {
            this.fileName = fileName;
            this.fileIndex = index;
            this.fileCount = total;
            show(0, -1);
        }

        @Override
        public void bytesRead(long read, long total) {
            show(read, total);
        }

        private void show(long read, long total) {
            // overall progress: finished files + fraction of the current one
            double fileFraction = total > 0 ? (double) read / total : 0;
            int value = (int) (1000 * (fileIndex + fileFraction) / fileCount);
            String size = total > 0 ? String.format(" (%.1f / %.1f MB)", read / 1e6, total / 1e6)
                    : read > 0 ? String.format(" (%.1f MB)", read / 1e6) : "";
            String text = format(uiStructure.getString("download.progress.file.text", "File {0} / {1}: {2}"),
                    fileIndex + 1, fileCount, fileName) + size;
            SwingUtilities.invokeLater(() -> {
                progressBar.setIndeterminate(false);
                progressBar.setValue(value);
                fileLabel.setText(text);
            });
        }
    }
}