# 2-gafas-wearos-swe2710s26

## Description
This repository contains the work for team gafas in the spring 26 section of SWE 2170.
The design involves a smartwatch-based heart rate monitoring application intended for trade workers performing physically demanding tasks. The will app continuously tracks heart rate data and presents key pieces of information, such as current BPM, hourly average BPM, daily average BPM, and high-impact activity duration. These pieces of information will be displayed in a simple, readable interface designed for use during work.

### Design
The application follows a MVC architecture, currently organized into presentation and data layers.
**Presentation Layer (presentation package)**
This layer is responsible for the user interface and handling user interactions.
**Data Layer (data package)**
This layer is responsible for abstracting the data source from the rest of the application.

## Installation Instructions

To build and run this application on a Wear OS device, you'll need Android Studio and a connected Wear OS device (either a physical watch or an emulator).
### Prerequisites
* Android Studio
* A Wear OS device or emulator
### Using Android Studio
This is the simplest method to get the app running
Set Up Your Device:
* Emulator:
  * In Android Studio, open the Device Manager (View > Tool Windows > Device Manager).
  * Click Create Device, select the Wear OS category, and choose a suitable hardware profile.
  * Select a system image for Wear OS 3 or higher. Download it if prompted.
  *  Finish the setup and launch the emulator from the Device Manager.
* Physical Watch:
  * Enable developer options on your watch by going to Settings > System > About and tapping the Build number seven times.
  * Go to Settings > Developer options and enable ADB debugging. If you are connecting over Wi-Fi, also enable Wi-Fi debugging.
  * Connect the watch to your computer. You can pair it via Wi-Fi from the Device Manager or connect it via USB
Build and Run:
* Ensure your watch or emulator is selected in the device dropdown menu at the top of the Android Studio window.
* Click the Run 'app' button
* Android Studio will automatically build the project with Gradle, install the app on your selected device, and launch it.

**[https://developer.android.com/studio/run/device#connect](see for more details)**


## Adding files

* [Create](https://docs.gitlab.com/ee/user/project/repository/web_editor.html#create-a-file) or [upload](https://docs.gitlab.com/ee/user/project/repository/web_editor.html#upload-a-file) files
* [Add files using the command line](https://docs.gitlab.com/topics/git/add_files/#add-files-to-a-git-repository) or push an existing Git repository with the following command:

```
cd existing_repo
git remote add origin https://gitlab.com/msoe.edu/sdl/y26swe2710-hasker/2-gafas-wearos-swe2710s26.git
git branch -M main
git push -uf origin main
```

#### Unit Testing
 The business logic for safety alerts and heart rate analysis is verified using JUnit and MockK for vibration and flow mocking.
​
 - **Location**: `app/src/test/java/com/example/measuredatacompose/data/HealthServicesRepositoryTest.kt`
 - **How to Run**: Right-click the `HealthServicesRepositoryTest` file in the project view and select **Run 'HealthServicesRepositoryTest'**.
 - **Coverage**: 
    - heart rate range calculations
    - haptic feedback triggers

## Authors 

* Gabe Ovalle: ovalleg@msoe.edu
* Jamie Martig: martigj@msoe.edu
* John Eckberg: eckbergj@msoe.edu
* Logan Collins: collinsl@msoe.edu

## Credits/acknowledgements

The starting point for this lab is based on the [Open Source Health Services Sample](https://github.com/android/health-samples) written by the Android Orginization 