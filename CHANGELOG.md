# Changelog
## [Unreleased]
### Added
- Instructions to download SAM3 model.
- `MicLearner_Plugin`: new ImageJ entry point that opens the main window; only one window can be open at a time.
- **Settings > Zoom** menu to change the UI scale of the plug-in, saved in the ImageJ preferences.

### Changed
- main window is now a Swing `JFrame` instead of an AWT `PlugInFrame`
- language menu uses radio buttons

### Fixed
- language preference was saved twice when changing language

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