# MIC-Learner

**MIC-Learner** is an educational ImageJ/Fiji plugin designed to help users discover, understand, and experiment with Artificial Intelligence models for microscopy—**without writing a single line of code**.
Developed by the **Multimodal Imaging Center (MIC) at Curie Institute**, it acts as a visual companion to the [MIC-Learning](https://github.com/MultimodalImagingCenter/MIC-Learning) plugin, providing pre-configured models, sample data, and guided explanations to help you get started with AI-based image analysis immediately.

> [!IMPORTANT]
> **Dependency:** MIC-Learner requires the [**MIC-Learning** ](https://github.com/MultimodalImagingCenter/MIC-Learning) plugin to be installed in your Fiji/ImageJ plugins folder to perform inference.

## Getting started
### Prerequisites
* **ImageJ or Fiji:** Download it [here](https://imagej.net/ij/download.html).
* **Java 8:** Standard for Fiji, bundled with all Fiji Stable versions (except the portable one)
    * *Note: If you wish to use TensorFlow models, you must run ImageJ/Fiji with Java 11.*
* **MIC-Learning:** Ensure the MIC-Learning plugin is already installed.

### Installation
#### Build from source
To build the repository from source you will need [Maven](https://maven.apache.org) and a Java JDK installed on your system and available in your PATH.
1. **Download and Build:** Clone the repository and compile the plugin using Maven:
   ```bash
   mvn package -f pom.xml
   ```
2. **Install the JAR:** Locate the `target` folder. Copy the **shaded** JAR file (`MIC-Learner-x.x.x-shaded.jar`) into the `plugins` folder of your ImageJ/Fiji directory.
3. **Launch:** Restart ImageJ/Fiji. You will find the plugin under `Plugins > MIC-Learning > MIC-Learner`.

## Usage

### Educational Interface
Located under `Plugins > MIC-Learning > MIC-Learner`.
The main interface is designed for exploration. It allows users to browse different AI models through two different lenses:
* **By Architecture:** Understand the technical differences between models like YOLO, U-Net, and Transformers.
* **By Application:** Find the right tool for specific tasks such as segmentation, detection, or classification.

The tasks are divided into 4 main categories:
* Image Classification
* Object Detection 
* Image Segmentation (semantic or instance segmentation) 
* Image Enhancement (denoising)


The provided algorithms corresponds to classics in computer vision:
* Random Forest (using Weka)
* Multi-Layered Perceptron (MLP)
* Convolutional Neural Network (CNN)
* You Only Look Once (YOLO)
* U-Net

Each algorithm comes with detailed explanations. You can run tests using the **provided sample images** to see the results instantly, or apply the models to your **own open images**.

### Automatic Model Downloader
Located under `Plugins > MIC-Learning > Donwload models`.
To save you from manual configuration, MIC-Learner includes a dedicated downloader module. This tool automatically fetches model weights, configuration files, and sample images from various repositories. Once downloaded, these models are automatically organized and ready for use within both MIC-Learner and MIC-Learning.

> [!NOTE] Included Models & Data
> The plugin provides easy access to:
> - **Custom Models:** Pre-trained models developed by our team. Hosted on [Zenodo](https://doi.org/10.5281/zenodo.20138093).
> - **BioImage Model Zoo models** Including [Mitochondria Segmentation](https://zenodo.org/records/6406804) and [Nuclei Segmentation](https://zenodo.org/records/6647674).
> - **Ultralytics YOLO11:** Both [Object Detection](https://mlrepo.djl.ai/model/cv/object_detection/ai/djl/pytorch/yolo11n/0.0.1/yolo11n.zip) and [Instance Segmentation](https://mlrepo.djl.ai/model/cv/instance_segmentation/ai/djl/pytorch/yolo11n-seg/0.0.1/yolo11n-seg.zip) versions. Hosted on DJL repository.
> - **Meta SAM2 (Segment Anything):** 
>   - The [torchscript hiera-tiny](https://mlrepo.djl.ai/model/cv/mask_generation/ai/djl/pytorch/sam2-hiera-tiny/0.0.1/sam2-hiera-tiny.zip) version. Hosted on DJL repository.
>   - The pytorch versions, hosted on META's repository: [hiera-tiny](https://dl.fbaipublicfiles.com/segment_anything_2/092824/sam2.1_hiera_tiny.pt), [hiera-small](https://dl.fbaipublicfiles.com/segment_anything_2/092824/sam2.1_hiera_small.pt), [hiera-base-plus](https://dl.fbaipublicfiles.com/segment_anything_2/092824/sam2.1_hiera_base_plus.pt) and [hiera-large](https://dl.fbaipublicfiles.com/segment_anything_2/092824/sam2.1_hiera_large.pt)

## License
Distributed under Curie Institute License. See `LICENSE` for more information.