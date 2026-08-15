# Refactor Data Layer for Boilerplate-Free Updates

The goal is to simplify the data management by moving to mutable models and a generic repository pattern. This allows updating any field directly via a lambda with receiver, eliminating the need for individual getter/setter methods in repositories and view models.

## User Review Required

> [!IMPORTANT]
> This change introduces **mutability** to the data classes (switching `val` to `var`). While this simplifies code, it requires discipline not to mutate state outside of the repository's `update` block to ensure `DataStore` correctly persists changes and `StateFlow` emits updates.

## Proposed Changes

### Data Layer Core
---
#### [NEW] [BaseRepository.kt](file:///mnt/data/Developement/SSHorty/app/src/main/java/de/frinshy/sshorty/data/BaseRepository.kt)
Create a generic base class that wraps `JsonDataStore` and provides a generic `update` method.

### Models
---
#### [MODIFY] [Settings.kt](file:///mnt/data/Developement/SSHorty/app/src/main/java/de/frinshy/sshorty/data/models/Settings.kt)
Change properties from `val` to `var`.

#### [MODIFY] [Data.kt](file:///mnt/data/Developement/SSHorty/app/src/main/java/de/frinshy/sshorty/data/models/Data.kt)
Change properties from `val` to `var` in both `Data` and `Server`. Keep `id` as `val`.

#### [NEW] [AppData.kt](file:///mnt/data/Developement/SSHorty/app/src/main/java/de/frinshy/sshorty/data/models/AppData.kt)
Move `AppData` out of `AppRepository.kt` into its own file and make it mutable.

### Repositories
---
#### [MODIFY] [SettingsRepository.kt](file:///mnt/data/Developement/SSHorty/app/src/main/java/de/frinshy/sshorty/data/SettingsRepository.kt)
Inherit from `BaseRepository<Settings>` and remove manual getters/setters.

#### [MODIFY] [DataRepository.kt](file:///mnt/data/Developement/SSHorty/app/src/main/java/de/frinshy/sshorty/data/DataRepository.kt)
Inherit from `BaseRepository<Data>` and remove manual getters/setters.

#### [MODIFY] [AppRepository.kt](file:///mnt/data/Developement/SSHorty/app/src/main/java/de/frinshy/sshorty/data/AppRepository.kt)
Inherit from `BaseRepository<AppData>`, remove `AppData` declaration, and remove manual update methods.

### Dependency Injection & ViewModels
---
#### [MODIFY] [DataModule.kt](file:///mnt/data/Developement/SSHorty/app/src/main/java/de/frinshy/sshorty/di/DataModule.kt)
Update imports and reference to `AppData`.

#### [MODIFY] [SettingsViewModel.kt](file:///mnt/data/Developement/SSHorty/app/src/main/java/de/frinshy/sshorty/components/settings/SettingsViewModel.kt)
Update to use the new generic `update` method.

## Verification Plan

### Automated Tests
- I will verify that the project still compiles by running `./gradlew assembleDebug`.
- If there are existing tests for repositories, I will update and run them.

### Manual Verification
- Verify that setting dark mode or dynamic colors still works in the UI (if available).
- Check that logs don't show any DataStore corruption or flow update issues.
