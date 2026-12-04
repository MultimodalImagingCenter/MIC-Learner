# Changelog
## [Unreleased]
### Added
- Instructions to download SAM3 model.
- `MicLearner_Plugin`: new ImageJ entry point that opens the main window; only one window can be open at a time.
- **Settings > Zoom** menu to change the UI scale of the plug-in, saved in the ImageJ preferences.
- example models can be downloaded from the description page: models not installed are marked in the list, and the select button becomes **Download** (progress dialog with cancel, checksums verified).

### Changed
- main window is now a Swing `JFrame` instead of an AWT `PlugInFrame`
- language menu uses radio buttons
- the run page only opens for installed example models
- **Download models** plug-in uses the same progress dialog as MicLearner: progress bar, cancel button and error messages
- **Download models** plug-in opens faster: the "(Installed)" check no longer verifies the checksums 
- new version of the Zenodo record ([24832855](https://zenodo.org/records/24832855))

### Fixed
- language preference was saved twice when changing language
- an interrupted model download no longer leaves a partial file
- examples sharing a model (YOLO detection, semantic and instance segmentation) could not be downloaded from MicLearner: the model to download is now the one whose files include the example's `usecase.properties`

## [1.1.0] - 2026-05-15
### Added
- **model download**: New plug-in for automated AI model installation from Zenodo or custom URLs with **models manifest architecture**: JSON file supporting selective ZIP extraction and custom destination paths.

### Fixed
- get resources with windows path

### Changed
- remove all forms created by the ui designer, replace them by swing java components

## [1.0.0] - 2026-01-09
### Added 
- First stable version