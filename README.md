# Exit Code Roast

A JetBrains IDE plugin that shows a sarcastic notification whenever a run, build, or test fails.
The roasts are written in Korean.

This project is under development and does not show any notifications yet.

## Requirements

- IntelliJ IDEA or WebStorm 2025.3 or later
- JDK 21 to build from source

## Build

```bash
./gradlew build
```

To create an installable plugin ZIP in `build/distributions/`:

```bash
./gradlew buildPlugin
```

To try the plugin in a separate IDE instance:

```bash
./gradlew runIde
```

## License

[MIT](LICENSE)
