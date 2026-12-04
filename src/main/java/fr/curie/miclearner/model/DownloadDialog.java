package fr.curie.miclearner.model;

import fr.curie.miclearner.panel.ModelDownloadDialog;
import fr.curie.miclearner.structure.StructureManager;
import ij.IJ;
import ij.gui.GenericDialog;
import javax.swing.*;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

public class DownloadDialog {

    private final ModelManager modelManager;

    public DownloadDialog(ModelManager modelManager) {
        this.modelManager = modelManager;
    }

    public void show() throws IOException {
        Map<String, ModelDefinition> models = modelManager.getRegistry().getAvailableModels();
        IJ.log("\navailable models: " + models.keySet());
        String[] modelIds = models.keySet().toArray(new String[0]);

        // 1. Setup Dialog
        GenericDialog gd = new GenericDialog("Download Models");
        gd.addMessage("Select models to download:");

        for (int i = 0; i < modelIds.length; i++) {
            ModelDefinition def = models.get(modelIds[i]);

            // files presence only: verifying the checksums of big files would delay the dialog
            boolean isComplete = modelManager.isModelComplete(modelIds[i], false);

            String label = def.getDisplayName();
            if (isComplete) {
                label += " (Installed)";
            }

            gd.addCheckbox(label, false);
        }

        String title = "Instructions to download SAM3 model";
        String message = "The SAM3 checkpoints are available on the SAM3 HuggingFace repository (huggingface.co/facebook/sam3).\n" +
                "To download them, you need to:\n" +
                "   1/ Create a Hugging Face account.\n" +
                "   2/ Inside Meta's SAM3 HuggingFace repository, open the \"Files and versions\" tab.\n" +
                "   3/ Request access. " +
                "The authorization process usually takes no more than one hour.\n" +
                "   4/ Once your access request is approved, you can download the checkpoint file: \"sam3.pt\".\n" +
                "   5/ If it does not exist, create a \"models\" folder inside the ImageJ/Fiji directory. " +
                "Copy the model file inside it.\n";
        gd.addButton("SAM3 model", e -> {
            JOptionPane.showMessageDialog(gd, message, title, JOptionPane.INFORMATION_MESSAGE);
        });

        gd.showDialog();

        if (gd.wasCanceled()) return;

        // 2. Identify selection
        List<String> toDownload = new ArrayList<>();
        for (int i = 0; i < modelIds.length; i++) {
            if (gd.getNextBoolean()) {
                toDownload.add(modelIds[i]);
            }
        }

        // 3. Process Download in a separate thread
        if (!toDownload.isEmpty()) {
            executeDownloadTask(toDownload);
        } else {
            IJ.log("no models selected");
        }
    }

    /**
     * Downloads the models one after the other, each in the progress dialog used by MicLearner
     * (progress bar, cancel button, error messages). Cancelling a download stops the remaining ones.
     */
    private void executeDownloadTask(List<String> modelIds) {
        StructureManager uiStructure = StructureManager.getInstance();
        List<String> installed = new ArrayList<>();
        List<String> failed = new ArrayList<>();

        for (String id : modelIds) {
            String modelName = modelManager.getRegistry().getModel(id).getDisplayName();
            ModelDownloadDialog.Result result = onEventThread(
                    () -> ModelDownloadDialog.downloadModel(null, id, modelName, uiStructure));
            if (result == ModelDownloadDialog.Result.CANCELLED) {
                IJ.log("Download cancelled");
                return;
            }
            (result == ModelDownloadDialog.Result.SUCCESS ? installed : failed).add(modelName);
        }

        // errors were already shown by the progress dialog
        if (failed.isEmpty()) {
            IJ.showMessage("Download Models", "Models installed: " + String.join(", ", installed));
        }
    }

    /** Runs {@code task} on the Swing event thread and waits for its result (the plugin runs on its own thread) */
    private static <T> T onEventThread(Supplier<T> task) {
        if (SwingUtilities.isEventDispatchThread()) return task.get();
        AtomicReference<T> result = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> result.set(task.get()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (InvocationTargetException e) {
            throw new RuntimeException(e.getCause());
        }
        return result.get();
    }
}