package fr.curie.miclearner.model;

import ij.plugin.PlugIn;
import ij.IJ;

public class ModelDownloader_Plugin implements PlugIn {

    @Override
    public void run(String arg) {
        try {

            ModelManager manager = ModelCatalog.getInstance().getManager();
            if (manager == null) {
                IJ.error("The models list could not be downloaded");
                return;
            }


            DownloadDialog dialog = new DownloadDialog(manager);
            dialog.show();

        } catch (Exception e) {
            IJ.error("Test Plugin Error", e.getMessage());
            e.printStackTrace();
        }
    }
}
