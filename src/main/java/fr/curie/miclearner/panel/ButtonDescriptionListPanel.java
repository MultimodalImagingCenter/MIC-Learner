package fr.curie.miclearner.panel;

import fr.curie.miclearner.MainApplication_Frame;
import fr.curie.miclearner.model.ModelCatalog;
import fr.curie.miclearner.structure.ContentLoader;

import javax.swing.*;
import java.awt.event.ActionListener;

public class ButtonDescriptionListPanel extends GenericButtonListPanel {
    protected DescriptionPanel descriptionPanel;

    /**
     * Constructor for the generic button list panel.
     *
     * @param mainFrame   Reference to the main application frame.
     * @param pageTitle   The title to display at the top of this page.
     * @param propertyKey The prefix for button name keys (e.g., "task." for "task.classification.name").
     */
    public ButtonDescriptionListPanel(MainApplication_Frame mainFrame, String pageTitle, String propertyKey) {

        super(mainFrame, pageTitle, propertyKey);

        // add the description panel to the right side
        descriptionPanel = new DescriptionPanel(uiStructure);
        getSplitPane().setRightComponent(descriptionPanel);
    }

    // (only for ModelListPanel and taskListPanel)
    // update the description Panel depending on clicked button
    public void displayDescriptionContent(String itemId, ActionListener selectAction){
        if (uiStructure == null) return;
        try {
            // Fetch title from properties
            String titleKey = propertyKey + "." + itemId + ".description.title";
            String title = uiStructure.getString(titleKey, "could not find title (" + propertyKey +"." + itemId + ")");

            // find markdown file path + fetch markdown content
            String markdownFilePath = uiStructure.getDescriptionPath(propertyKey, itemId);
            String htmlContent = ContentLoader.loadAndParseMarkdown(markdownFilePath);

            // Update the description panel
            descriptionPanel.updateContent(title, htmlContent, selectAction);

        } catch (Exception e) {
            String title = "Info for " + itemId;
            String message = "<html><body><i>No detailed description available.</i></body></html>";
            descriptionPanel.updateContentDisabled(title, message);
        }
    }

    // (only for SubModelsListPanel and SubTasksListPanel)
    // action of the select button under the model selection list:
    // opens the run page of the selected example model, after downloading it if   not installed
    protected ActionListener createExampleSelectAction(String progressText) {
        return e -> {
            String exampleId = descriptionPanel.getSelectedExampleId();
            if (exampleId == null || exampleId.trim().isEmpty()) {
                System.err.println("Missing information for the model : " + exampleId);
                return;
            }
            if (!ModelCatalog.getInstance().isInstalled(exampleId) && !downloadExample(exampleId)) return;
            mainFrame.navigateToRunPage(exampleId, progressText);
        };
    }

    /**
     * Asks the user to confirm, then downloads an example model.
     * @return true if the model is now installed
     */
    private boolean downloadExample(String exampleId) {
        String modelName = uiStructure.getString("example." + exampleId + ".description.title",
                uiStructure.getExampleName(exampleId));
        String message = ModelDownloadDialog.format(uiStructure.getString("download.confirm.text",
                "The model \"{0}\" is not installed.\nDo you want to download it now?"), modelName);
        int answer = JOptionPane.showConfirmDialog(this, message,
                uiStructure.getString("download.confirm.title", "Download model"), JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) return false;

        boolean downloaded = ModelDownloadDialog.download(this, exampleId, modelName, uiStructure);
        // some files may have been downloaded even if it failed
        descriptionPanel.refreshInstallStatus();
        return downloaded && ModelCatalog.getInstance().isInstalled(exampleId);
    }

    // Method to be called when this panel is shown
    public void onPanelShown() {
        if (descriptionPanel != null) {
            descriptionPanel.reset();
        }
    }
}
