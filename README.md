# Exit Code Roast

[한국어](README.ko.md)

A plugin for IntelliJ IDEA and WebStorm that roasts you with a sarcastic notification whenever a run, build, or test fails.
The roasts are written in Korean. There is no mild version.

> **빌드 실패 · 3연속**<br>
> 코드를 안 고치고 다시 누르면 결과가 바뀌나요?<br>
> UserService.java · 28번째 줄<br>
> `오류 위치로 이동` `다시 실행`

## What it notices

| Situation | Title | Buttons |
|---|---|---|
| A process ends with an exit code other than 0 | 서버 실행 실패 | Open the failed line, run again |
| A build fails | 빌드 실패 | Open the failed line, run again |
| Tests fail | 테스트 실패 | Show the failed test, run again |
| A running server prints an error | 서버 오류 발생 | Open the failed line, mute |

- Buttons that cannot do anything are hidden.
- From the 3rd failure in a row, the title shows the count. The first success after two or more failures gets its own roast.
- A server that stays up for 30 seconds counts as a success.
- Stopping a process yourself is not a failure.
- npm scripts and Maven goals count as a test or a build if their name contains a word like `test` or `build`.

### Errors of a running server

The plugin looks for `ERROR` log entries, exceptions, and the HTTP statuses 400 and 5xx in the console.
It shows at most one such notification every 10 seconds, and they do not count as failures in a row.
The mute button (`잠시 끄기`) turns them off until you restart the IDE.

## Privacy

Console output is only checked in memory. The plugin never stores it or sends it anywhere.

## Installation

Requires IntelliJ IDEA or WebStorm 2025.3 or later.

1. Build the plugin ZIP as described below.
2. In the IDE, open **Settings | Plugins**, click the gear icon, and choose **Install Plugin from Disk...**.
3. Select the ZIP in `build/distributions/`.

## Development

Requires JDK 21.

| Command | What it does |
|---|---|
| `./gradlew build` | Compiles the plugin and runs the tests |
| `./gradlew buildPlugin` | Creates the plugin ZIP in `build/distributions/` |
| `./gradlew runIde` | Opens a separate IDE with the plugin |
| `./gradlew verifyPlugin` | Checks compatibility with the IDEs listed in `gradle.properties` |

The roasts are in [`src/main/resources/roasts`](src/main/resources/roasts), one per line.

## License

[MIT](LICENSE)
