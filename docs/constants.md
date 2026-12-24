# Constants

All constants live in `:core:common/constants/AppConstants.kt`. Look there for values and for the groups they belong to.

## Rules

- A constant that two files share goes in `AppConstants`. A file-private constant stays beside its use.
- Modules that need constants declare `implementation(project(":core:common"))` in their `build.gradle.kts`.
- Exception: `:core:model` is pure JVM and cannot depend on `core:common`. Constants only used in `:core:model` stay there.
