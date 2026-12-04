package fr.curie.miclearner.model;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import ij.IJ;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ModelRegistry {

    private final Map<String, ModelDefinition> availableModels;
    private final ObjectMapper mapper; // The Jackson engine

    public ModelRegistry() {
        this.availableModels = new HashMap<>();
        this.mapper = new ObjectMapper();
    }

    public void loadDefinitions(String source) throws Exception {
        List<ModelDefinition> definitions;

        if (source.toLowerCase().startsWith("http")) {
            try (InputStream in = new URL(source).openStream()) {
                definitions = mapper.readValue(in, new TypeReference<List<ModelDefinition>>(){});
            } catch (IOException e) {
                IJ.log("Could not load definitions from: " + source + ":  " + e.getMessage());
                return;
            }
        } else {
            File localFile = new File(source);
            definitions = mapper.readValue(localFile, new TypeReference<List<ModelDefinition>>(){});
        }


        // Populate the registry
        for (ModelDefinition def : definitions) {
            availableModels.put(def.getId(), def);
        }
    }

    public Map<String, ModelDefinition> getAvailableModels() {
        return Collections.unmodifiableMap(availableModels);
    }

    public ModelDefinition getModel(String modelId) {
        return  availableModels.get(modelId);
    }

    /**
     * Finds the model that installs an example: the model with the same id, otherwise the model
     * whose files include the example's {@code <exampleId>/usecase.properties}
     * (several examples can share one model, e.g. the YOLO detection / semantic / instance examples).
     * @return the model, or null if no model installs this example
     */
    public ModelDefinition findModelForExample(String exampleId) {
        ModelDefinition model = availableModels.get(exampleId);
        if (model != null) return model;

        String useCasePath = exampleId + "/usecase.properties";
        for (ModelDefinition def : availableModels.values()) {
            if (def.getFiles() == null) continue;
            for (FileEntry entry : def.getFiles()) {
                if (FileEntry.ACTION_EXTRACT.equals(entry.getAction())) {
                    for (String path : entry.getExtractMap().values()) {
                        if (isSamePath(path, useCasePath)) return def;
                    }
                } else if (isSamePath(entry.getDestinationPath(), useCasePath)) {
                    return def;
                }
            }
        }
        return null;
    }

    private static boolean isSamePath(String path, String expected) {
        if (path == null) return false;
        String normalized = path.replace('\\', '/');
        while (normalized.startsWith("./")) normalized = normalized.substring(2);
        if (normalized.startsWith("/")) normalized = normalized.substring(1);
        return normalized.equals(expected);
    }
}
