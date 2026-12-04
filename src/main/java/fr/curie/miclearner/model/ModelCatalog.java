package fr.curie.miclearner.model;

import ij.IJ;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Properties;

/**
 * Gives access to the models that can be downloaded (listed in the models.json manifest)
 * and tells whether an example model is installed.
 */
public class ModelCatalog {

    public static final String MODELS_LIST_URL = "https://zenodo.org/records/24832855/files/models.json?download=1";

    private static final ModelCatalog INSTANCE = new ModelCatalog();

    private final FileSystemManager fsManager = new FileSystemManager(IJ.getDirectory("imagej"));
    private ModelManager manager;

    private ModelCatalog() {}

    public static ModelCatalog getInstance() {
        return INSTANCE;
    }

    /**
     * Returns the model manager, downloading the models list on the first call.
     * This accesses the network: do not call it from the Swing event thread.
     * @return the manager, or null if the models list could not be downloaded
     */
    public synchronized ModelManager getManager() throws Exception {
        if (manager == null) {
            ModelRegistry registry = new ModelRegistry();
            registry.loadDefinitions(MODELS_LIST_URL);
            // keep nothing if the list could not be downloaded, to retry next time
            if (registry.getAvailableModels().isEmpty()) return null;
            manager = new ModelManager(registry, fsManager, new ModelDownloader());
        }
        return manager;
    }

    /**
     * Fast, offline check that an example model is installed: its usecase.properties file
     * and the model folder it points to exist, and if the models list was already downloaded,
     * all the files it lists for this model exist. File hashes are not verified.
     */
    public boolean isInstalled(String exampleId) {
        // (synchronized read: the manager may be created by the download thread)
        ModelManager loadedManager;
        synchronized (this) {
            loadedManager = manager;
        }
        if (loadedManager != null) {
            ModelDefinition model = loadedManager.getRegistry().findModelForExample(exampleId);
            if (model != null && !loadedManager.isModelComplete(model.getId(), false)) return false;
        }


        File useCaseDir = fsManager.resolveDestination(exampleId).toFile();
        File useCaseFile = new File(useCaseDir, "usecase.properties");
        if (!useCaseFile.isFile()) return false;

        Properties useCaseProps = new Properties();
        try (InputStream is = Files.newInputStream(useCaseFile.toPath())) {
            useCaseProps.load(is);
        } catch (Exception e) {
            return false;
        }
        // same resolution as StructureManager.loadUseCase
        String relativeModelDirPath = useCaseProps.getProperty("model.folder", ".");
        if (relativeModelDirPath.isEmpty()) relativeModelDirPath = ".";
        return new File(useCaseDir, relativeModelDirPath).isDirectory();
    }
}