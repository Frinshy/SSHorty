# SSHorty

SSHorty is an Android application for managing SSH server configurations and executing remote
command snippets. It is built to streamline repetitive server tasks by allowing you to save
frequently used commands and run them with a single tap.

## Features

- **Server Management**: Store and organize multiple SSH server profiles (Host, Port, User,
  Password).
- **Command Snippets**: Save specific commands or scripts and link them to your servers.
- **Quick Execution**: Trigger saved commands directly from the main screen, see how they ended and
  read their output.
- **Server Status**: See at a glance which servers are reachable.
- **Modern UI**: Material 3 Expressive with dark theme, dynamic colors (Material You) and a layout
  that adapts to larger screens.
- **Privacy**: All server credentials and snippet data are stored locally on your device.

## Screenshots

| Snippets View                         | Servers View                        | Settings                              |
|:--------------------------------------|:------------------------------------|:--------------------------------------|
| ![Snippets](screenshots/snippets.png) | ![Servers](screenshots/servers.png) | ![Settings](screenshots/settings.png) |

## Basic Usage

1. **Configure Servers**: Add your remote machine details in the "Servers" section.
2. **Define Snippets**: Create a snippet, assign it a name, and provide the command you want to run.
3. **Execute**: Tap the snippet in the list to connect and run the command.

## Project Structure

A single-module app using Jetpack Compose, Hilt, Navigation 3 and DataStore. Code lives under
`app/src/main/java/de/frinshy/sshorty`:

| Package             | Contents                                                             |
|:--------------------|:---------------------------------------------------------------------|
| `core/model`        | Plain data classes: `Server`, `Snippet`, `Settings`, `CommandResult` |
| `core/data`         | DataStore persistence and the repositories the features depend on    |
| `core/ssh`          | Running commands over SSH and checking whether a server is reachable |
| `core/designsystem` | Theme and the components shared between screens                      |
| `feature/*`         | One package per screen: UI, UI state and view model                  |
| `navigation`        | Top-level destinations and back stack handling                       |
| `ui`                | The app shell: adaptive navigation around the current screen         |

Each screen observes a single `uiState` from its view model. View models depend on repository and
SSH interfaces, which is what lets the unit tests in `app/src/test` run them against fakes:

```
./gradlew testDebugUnitTest
```
