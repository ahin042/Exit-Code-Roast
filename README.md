<div align="center">

<img src="src/main/resources/META-INF/pluginIcon.svg" width="96" alt="">

# Exit Code Roast

**Your code failed. Your IDE has something to say about it.**<br>
Sarcastic notifications for every failed run, build, and test. There is no mild version.

![IntelliJ IDEA](https://img.shields.io/badge/IntelliJ%20IDEA-2025.3%2B-F0716B?logo=intellijidea&logoColor=white)
![WebStorm](https://img.shields.io/badge/WebStorm-2025.3%2B-F0716B?logo=webstorm&logoColor=white)
[![License](https://img.shields.io/badge/License-MIT-4B4D52)](LICENSE)

**English** · [한국어](README.ko.md)

<img src="docs/images/hero-en.png" width="840" alt="An IDE shows the notification &quot;Run failed. It failed. Nobody is surprised.&quot;">

</div>

## What it notices

<table align="center">
<tr>
<td><img src="docs/images/run-en.png" width="400" alt="Run failed"></td>
<td><img src="docs/images/build-en.png" width="400" alt="Build failed, 3 in a row"></td>
</tr>
<tr>
<td><img src="docs/images/test-en.png" width="400" alt="Tests failed"></td>
<td><img src="docs/images/server-en.png" width="400" alt="Server error"></td>
</tr>
</table>

| Situation | Buttons |
|---|---|
| 💥 A process ends with an exit code other than 0 | Go to error, run again |
| 🔨 A build fails | Go to error, run again |
| 🧪 Tests fail | Show the failed test, run again |
| 🔥 A running server prints an error | Go to error, mute |

- Buttons that cannot do anything are hidden.
- From the 3rd failure in a row, the title shows the count. The first success after two or more failures gets its own roast.
- A server that stays up for 30 seconds counts as a success.
- Stopping a process yourself is not a failure.
- npm scripts and Maven goals count as a test or a build if their name contains a word like `test` or `build`.

### Errors of a running server

The plugin looks for `ERROR` log entries, exceptions, and the HTTP statuses 400 and 5xx in the console.
It shows at most one such notification every 10 seconds, and they do not count as failures in a row.
The mute button turns them off until you restart the IDE.

## Pick a language

The roasts are in Korean until you type this in the **terminal of the IDE**:

```bash
error in english
```

To switch back:

```bash
error in korea
```

The next notification already uses the new language, and the choice survives a restart.
Terminal tabs that were open before the plugin was installed do not know the command, so open a new one.
It does not work in WSL or in terminals outside the IDE.

## Installation

Requires IntelliJ IDEA or WebStorm 2025.3 or later.

1. Build the plugin ZIP as described below.
2. In the IDE, open **Settings | Plugins**, click the gear icon, and choose **Install Plugin from Disk...**.
3. Select the ZIP in `build/distributions/`.

## Privacy

Console output is only checked in memory. The plugin never stores it or sends it anywhere.
The only thing it stores is the language you chose.

## Development

Requires JDK 21.

| Command | What it does |
|---|---|
| `./gradlew build` | Compiles the plugin and runs the tests |
| `./gradlew buildPlugin` | Creates the plugin ZIP in `build/distributions/` |
| `./gradlew runIde` | Opens a separate IDE with the plugin |
| `./gradlew verifyPlugin` | Checks compatibility with the IDEs listed in `gradle.properties` |

The roasts are in [`src/main/resources/roasts`](src/main/resources/roasts), one per line. The English ones are in [`en`](src/main/resources/roasts/en).

## License

[MIT](LICENSE)
