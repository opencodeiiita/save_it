# save_it

[![Android CI](https://github.com/opencodeiiita/save_it/actions/workflows/android-ci.yml/badge.svg)](https://github.com/opencodeiiita/save_it/actions/workflows/android-ci.yml)

<p align="center">
  <img src="design-submissions/app-icon/sameergera-pro/save_it-icon.png" alt="save_it App Icon" width="140" />
</p>

**Track smarter. Spend better. Save more.**

save_it is an open-source Android personal finance application designed to make expense tracking fast, intuitive, and effortless.

Built with Kotlin and Jetpack Compose, the application aims to simplify everyday money management without overwhelming users with complicated interfaces.

Developed as part of **OpenCode'26 | GeekHaven, IIIT Allahabad**.

---

## Overview

Managing personal finances shouldn't feel like a tedious task. save_it focuses on frictionless expense tracking, allowing users to record transactions with a simple text input.

For example:

`120 pizza #food`

The application identifies the amount, transaction description, and category through its quick-entry parser.

Our vision is to evolve save_it into a comprehensive, intelligent and privacy-conscious personal finance application.

## Current Features

- **Quick Expense Entry:** Record expenses using simple text commands.
- **Transaction Management:** Add, view and delete income and expense records.
- **Expense Categories:** Organize transactions into meaningful categories.
- **Home Dashboard:** View financial summaries and recent transactions.
- **Calendar View:** Explore daily transactions through an interactive calendar.
- **Expense Analytics:** Visualize spending across different categories.
- **Theme Customization:** Light, dark and system-based themes.
- **Currency Preferences:** Customize your preferred currency.
- **Local Storage:** Store financial data locally using Room Database.

## Project Roadmap

During OpenCode'26, we aim to introduce the following features and improvements:

- [ ] Modern and intuitive UI/UX
- [ ] Transaction editing, searching and filtering
- [ ] Monthly and category-wise budgeting
- [ ] Advanced spending analytics
- [ ] Savings goals and progress tracking
- [ ] Recurring expense management
- [ ] SMS-based transaction detection
- [ ] AI-assisted expense categorization
- [ ] Expense splitting and settlement management
- [ ] Android home-screen widgets
- [x] Automated testing and CI
- [ ] Improved accessibility and performance

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin |
| User Interface | Jetpack Compose + Material 3 |
| Architecture | MVVM + Clean Architecture |
| State Management | ViewModel + StateFlow |
| Navigation | Compose Navigation 2.8 |
| Dependency Injection | Koin 4.x |
| Local Database | Room + KSP |
| Preferences | DataStore Preferences |
| Build System | Gradle Kotlin DSL |

## Getting Started

### Prerequisites

- Android Studio
- Android SDK
- Compatible JDK
- Git
- Android emulator or physical Android device

### Installation

1. Fork this repository.
2. Clone your fork to your local machine.
3. Open the project in Android Studio.
4. Allow Gradle to synchronize and download the required dependencies.
5. Configure an Android emulator or connect a physical device.
6. Build and run the application.

For detailed setup instructions, prerequisites, build steps, and troubleshooting, see the **[Installation Guide](Installation.md)**.

## Project Architecture

save_it follows MVVM and Clean Architecture principles, separating the application into three major layers.

- **UI Layer:** Handles screens, user interactions, navigation and UI state.
- **Domain Layer:** Contains business logic, domain models, repository interfaces and use cases.
- **Data Layer:** Handles database operations, repository implementations and user preferences.

Dependency injection is managed using Koin, while reactive state management is implemented through Kotlin StateFlow.

## Project Structure

```
app/src/main/java/com/phi/nance/
├── PhiNanceApp.kt
├── MainActivity.kt
├── domain/
│   ├── model/
│   ├── repository/
│   └── usecase/
├── data/
│   ├── local/
│   │   ├── entity/
│   │   ├── dao/
│   │   └── AppDatabase.kt
│   ├── datastore/
│   └── repository/
├── di/
│   ├── AppModule.kt
│   └── DatabaseModule.kt
└── ui/
    ├── theme/
    ├── navigation/
    ├── components/
    └── screens/
        ├── home/
        ├── transactions/
        ├── analytics/
        ├── settings/
        └── add/
```

## Technical Design

### Quick Entry Parser

The quick-entry parser processes an amount, transaction description and optional category.

Examples:

| Input | Transaction |
|---|---|
| `120 pizza #food` | Food expense |
| `250 cab #transport` | Transport expense |
| `500 shopping` | Uncategorized expense |
| `-1000 salary #income` | Income |

Transactions without a specified category default to `Category.OTHER`.

### Navigation

The application uses typed navigation routes with Kotlin serialization and Compose Navigation.

### State Management

Screens observe UI state using `StateFlow` and `collectAsStateWithLifecycle()`. ViewModels manage business interactions and combine reactive data streams.

### Database and Preferences

Room Database manages transaction persistence, while DataStore handles currency, theme and accent color preferences.

Database schema changes must preserve existing user data through appropriate migrations.

## Continuous Integration (CI)

Every push to `main` and every pull request targeting `main` automatically runs the **Android CI** GitHub Actions workflow (`.github/workflows/android-ci.yml`):

1. Sets up **JDK 17 (Temurin)**, **Android SDK** (`compileSdk 36`), and **Gradle 9.3.1** with automatic dependency/wrapper caching via `gradle/actions/setup-gradle@v4`.
2. Executes all unit tests using `./gradlew testDebugUnitTest` and uploads HTML test reports (`unit-test-reports`) even on failure for debugging.
3. Builds the debug APK using `./gradlew assembleDebug` and uploads `app-debug.apk` (`app-debug-apk`) as a downloadable workflow artifact on success.
4. Fails the check immediately if compilation or any unit test fails.

## Contributing

Contributions are welcome from developers of all experience levels.

Whether you're new to Android development or experienced with Kotlin and Jetpack Compose, there are opportunities to contribute through documentation, UI/UX, testing, bug fixes and feature development.

### Contribution Workflow

1. Fork the repository.
2. Explore the available GitHub issues.
3. Read the issue description and acceptance criteria.
4. Follow the assignment rules for the respective issue.
5. Create a separate branch for your contribution.
6. Implement and test your changes.
7. Submit a pull request using the official PR template.
8. Address any feedback provided during the review.

### Development Guidelines

- Follow the existing MVVM and Clean Architecture structure.
- Write clean, readable and maintainable code.
- Use reusable Compose components wherever possible.
- Avoid unnecessary dependencies.
- Test your changes before submitting a pull request.
- Do not commit API keys, credentials or personal financial information.
- Keep pull requests focused on the assigned issue.

## OpenCode'26

save_it is a participating project in **OpenCode'26**, organized by GeekHaven, IIIT Allahabad.

Issues will be released throughout the event with different difficulty levels and point allocations.

Participants must follow the official OpenCode contribution, assignment and pull request guidelines. All issue announcements and project-related discussions will take place in the respective Discord channel.

## Acknowledgements

Thanks to GeekHaven, the OpenCode organizing team, and all contributors helping build save_it.

**Happy contributing!**
