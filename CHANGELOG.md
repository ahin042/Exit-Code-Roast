# Changelog

## Unreleased

### Changed

- Notifications follow the language of the IDE until you choose one: Korean if the IDE is in Korean, and English otherwise. If they have switched to English for you, type `error in korea` in the terminal of the IDE to switch back.

## 0.1.0 - 2026-12-27

### Added

- Notifications with sarcastic roasts for failed runs, builds, and tests
- One notification per failure, even when Gradle reports it as a run, a build, and a test
- Buttons that open the failed source line or test, and that run it again
- The number of failures in a row, with special roasts for the 3rd, 5th, and 10th
- A notification for the first success after at least two failures
- Notifications for errors in the console of a running server, and a button that mutes them until the IDE is restarted
- Roasts in Korean and English, and the terminal commands `error in korea` and `error in english` to choose between them
- Support for IntelliJ IDEA and WebStorm 2025.3 and later
