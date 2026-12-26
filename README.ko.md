<div align="center">

<img src="src/main/resources/META-INF/pluginIcon.svg" width="96" alt="">

# Exit Code Roast

**코드가 실패하면, IDE가 한마디 합니다.**<br>
실행, 빌드, 테스트가 실패할 때마다 비꼬는 알림을 띄웁니다. 순한맛은 없습니다.

![IntelliJ IDEA](https://img.shields.io/badge/IntelliJ%20IDEA-2025.3%2B-F0716B?logo=intellijidea&logoColor=white)
![WebStorm](https://img.shields.io/badge/WebStorm-2025.3%2B-F0716B?logo=webstorm&logoColor=white)
[![라이선스](https://img.shields.io/badge/라이선스-MIT-4B4D52)](LICENSE)

[English](README.md) · **한국어**

<img src="docs/images/hero-ko.png" width="840" alt="IDE 오른쪽 아래에 뜬 서버 실행 실패 알림">

</div>

## 알림이 뜨는 경우

<table align="center">
<tr>
<td><img src="docs/images/run-ko.png" width="400" alt="서버 실행 실패 알림"></td>
<td><img src="docs/images/build-ko.png" width="400" alt="빌드 실패 3연속 알림"></td>
</tr>
<tr>
<td><img src="docs/images/test-ko.png" width="400" alt="테스트 실패 알림"></td>
<td><img src="docs/images/server-ko.png" width="400" alt="서버 오류 발생 알림"></td>
</tr>
</table>

| 상황 | 버튼 |
|---|---|
| 💥 프로세스가 0이 아닌 종료 코드로 끝남 | 오류 위치로 이동, 다시 실행 |
| 🔨 빌드 실패 | 오류 위치로 이동, 다시 실행 |
| 🧪 테스트 실패 | 실패한 테스트 보기, 다시 실행 |
| 🔥 켜져 있는 서버에서 오류 발생 | 오류 위치로 이동, 잠시 끄기 |

- 쓸 수 없는 버튼은 숨깁니다.
- 3번 이상 연속으로 실패하면 제목에 횟수가 붙습니다. 2번 이상 실패한 뒤 처음 성공하면 성공 멘트가 뜹니다.
- 서버가 30초 동안 켜져 있으면 성공으로 봅니다.
- 직접 정지한 실행은 실패로 세지 않습니다.
- npm 스크립트와 Maven 작업은 이름에 `test`나 `build` 같은 단어가 있으면 테스트나 빌드로 봅니다.

### 켜져 있는 서버의 오류

콘솔에서 `ERROR` 로그, 예외, HTTP 상태 코드 400과 5xx를 찾습니다.
알림은 10초에 한 번만 뜨고, 연속 실패 횟수에는 들어가지 않습니다.
`잠시 끄기`를 누르면 IDE를 다시 켤 때까지 이 알림만 뜨지 않습니다.

## 언어 바꾸기

처음에는 한국어로 나옵니다. 영어로 바꾸려면 **IDE 안의 터미널**에 이렇게 입력합니다.

```bash
error in english
```

다시 한국어로 바꾸려면 이렇게 입력합니다.

```bash
error in korea
```

바로 다음 알림부터 바뀌고, IDE를 다시 켜도 유지됩니다.
플러그인을 설치하기 전에 열어 둔 터미널 탭에서는 명령어를 쓸 수 없으니 새 탭을 열어 주세요.
WSL이나 IDE 밖의 터미널에서는 쓸 수 없습니다.

## 설치

IntelliJ IDEA 또는 WebStorm 2025.3 이상이 필요합니다.

1. 아래 방법으로 플러그인 ZIP을 만듭니다.
2. IDE에서 **Settings | Plugins**를 열고 톱니바퀴 아이콘을 눌러 **Install Plugin from Disk...** 를 선택합니다.
3. `build/distributions/`에 있는 ZIP을 선택합니다.

## 개인정보

콘솔 내용은 메모리에서만 검사합니다. 저장하거나 외부로 보내지 않습니다.
저장하는 것은 선택한 언어뿐입니다.

## 개발

JDK 21이 필요합니다.

| 명령어 | 하는 일 |
|---|---|
| `./gradlew build` | 컴파일하고 테스트를 실행합니다 |
| `./gradlew buildPlugin` | `build/distributions/`에 플러그인 ZIP을 만듭니다 |
| `./gradlew runIde` | 플러그인이 설치된 별도의 IDE를 엽니다 |
| `./gradlew verifyPlugin` | `gradle.properties`에 적힌 IDE와 호환되는지 검사합니다 |

멘트는 [`src/main/resources/roasts`](src/main/resources/roasts)에 한 줄에 하나씩 있습니다. 영어 멘트는 [`en`](src/main/resources/roasts/en) 폴더에 있습니다.

## 라이선스

[MIT](LICENSE)
