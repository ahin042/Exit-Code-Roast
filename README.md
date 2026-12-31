# Exit Code Roast

English | [한국어](README.ko.md)

[![Build](https://github.com/ahin042/Exit-Code-Roast/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/ahin042/Exit-Code-Roast/actions/workflows/build.yml)

Your code failed, and your IDE has something to say about it.

![A failed run and the notification that roasts it](docs/images/hero-en.png)

Exit Code Roast is a plugin for IntelliJ IDEA and WebStorm that shows a sarcastic notification whenever a run, a build or a test fails. It also notices errors in the console of a server that keeps running.

- Works in IntelliJ IDEA and WebStorm 2025.3 and later.
- Shows one notification per failure, and none when you stop a process yourself.
- Speaks Korean and English.
- There is no mild version.

## Notifications

<table>
<tr>
<td align="center"><img width="380" alt="Run failed notification" src="docs/images/run-en.png" /><br/>A process ends with an exit code other than 0</td>
<td align="center"><img width="380" alt="Build failed notification, 3 in a row" src="docs/images/build-en.png" /><br/>A build fails</td>
</tr>
<tr>
<td align="center"><img width="380" alt="Tests failed notification" src="docs/images/test-en.png" /><br/>Tests fail</td>
<td align="center"><img width="380" alt="Server error notification" src="docs/images/server-en.png" /><br/>A running server prints an error</td>
</tr>
</table>

- From the 3rd failure in a row, the title shows the count. The 3rd, 5th and 10th get their own roasts.
- The first success after two or more failures gets a roast, too.
- A server that stays up for 30 seconds counts as a success.
- npm scripts and Maven goals count as a test or a build if their name contains a word like `test` or `build`.

### Errors of a running server

The plugin looks for `ERROR` log entries, exceptions, and the HTTP statuses 400 and 5xx. It shows at most one of these notifications every 10 seconds, and they don't count as failures in a row.

## Install

The plugin isn't on JetBrains Marketplace yet, so you build it yourself. You need JDK 21.

1. Build the plugin.

   ```bash
   ./gradlew buildPlugin
   ```

2. In your IDE, open `Settings > Plugins`, click the gear icon and choose `Install Plugin from Disk...`.
3. Select the zip file in `build/distributions`.

## Use

There is nothing to set up. Fail at something, and use the buttons of the notification.

| Button | Result |
|---|---|
| Go to error | Opens the line that failed |
| Show failed test | Opens the test that failed |
| Run again | Repeats the run, build or test |
| Mute for now | Turns off server errors until you restart the IDE |

Buttons that can't do anything are hidden.

## Language

Notifications are in Korean if your IDE is in Korean, and in English otherwise. To choose the language yourself, type this in the terminal of your IDE:

```bash
error in english
```

```bash
error in korea
```

The change applies from the next notification and carries over IDE restarts.

- If a terminal tab doesn't know the command, open a new one. Tabs from before the plugin was installed don't have it.
- The command doesn't work in WSL or in terminals outside the IDE.

## Edit the roasts

Every roast is one line in [`roasts`](src/main/resources/roasts) (Korean) or [`roasts/en`](src/main/resources/roasts/en) (English).

```text
[condition] roast
[partial] {failed} of {total} failed. The other {passed} just haven't noticed yet.
```

Lines without a condition always apply. `{total}`, `{failed}` and `{passed}` are replaced with the test counts.

| File | Conditions |
|---|---|
| `test.txt` | `partial` (two or more failed, some passed), `all` (all failed), `one` (only one failed), `passed` (at least one passed) |
| `console.txt` | HTTP status, such as `500` |
| `streak.txt` | Failures in a row, such as `3` |

Rebuild the plugin to see your changes.

## Privacy

The plugin collects no data and makes no network connections. Console output is only checked in memory and never stored. The only thing it saves is the language you chose.

## Development

| Command | What it does |
|---|---|
| `./gradlew runIde` | Starts an IDE with the plugin installed |
| `./gradlew build` | Builds and runs the tests |
| `./gradlew verifyPlugin` | Checks compatibility with IntelliJ IDEA 2025.3.4 |

GitHub Actions also checks WebStorm and the versions up to 2026.3.2.

The code is in `src/main/kotlin/com/ahin042/exitcoderoast`.

| Folder | Contents |
|---|---|
| `listener` | Detects failed runs, builds and tests, and merges duplicates |
| `console` | Finds errors in the console of a running server |
| `location` | Finds the file and line in the output |
| `message` | Roasts, texts and languages |
| `streak` | Counts failures in a row |
| `notify` | The notification |
| `action` | The buttons of the notification |
| `terminal` | The `error` command |

## License

[MIT](LICENSE)
