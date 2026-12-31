# Exit Code Roast

[English](README.md) | 한국어

[![빌드 상태](https://github.com/ahin042/Exit-Code-Roast/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/ahin042/Exit-Code-Roast/actions/workflows/build.yml)

코드가 실패하면 IDE가 한마디 합니다.

![실행이 실패하자 비꼬는 알림이 뜬 화면](docs/images/hero-ko.png)

실행, 빌드, 테스트가 실패할 때마다 비꼬는 알림을 띄우는 IntelliJ IDEA와 WebStorm 플러그인입니다. 켜져 있는 서버의 콘솔에 오류가 찍혀도 알려줍니다.

- 2025.3 이상의 IntelliJ IDEA와 WebStorm에서 동작합니다.
- 실패 한 번에 알림도 한 번만 뜹니다. 직접 정지한 실행은 실패로 세지 않습니다.
- 한국어와 영어를 지원합니다.
- 순한맛은 없습니다.

## 알림

<table>
<tr>
<td align="center"><img width="380" alt="서버 실행 실패 알림" src="docs/images/run-ko.png" /><br/>프로세스가 0이 아닌 종료 코드로 끝났을 때</td>
<td align="center"><img width="380" alt="빌드 실패 3연속 알림" src="docs/images/build-ko.png" /><br/>빌드가 실패했을 때</td>
</tr>
<tr>
<td align="center"><img width="380" alt="테스트 실패 알림" src="docs/images/test-ko.png" /><br/>테스트가 실패했을 때</td>
<td align="center"><img width="380" alt="서버 오류 발생 알림" src="docs/images/server-ko.png" /><br/>켜져 있는 서버에서 오류가 났을 때</td>
</tr>
</table>

- 3번 이상 연속으로 실패하면 제목에 횟수가 붙습니다. 3번, 5번, 10번째에는 전용 멘트가 나옵니다.
- 2번 이상 실패한 뒤 처음 성공하면 성공 멘트가 나옵니다.
- 서버가 30초 동안 켜져 있으면 성공으로 봅니다.
- npm 스크립트와 Maven 작업은 이름에 `test`나 `build` 같은 낱말이 있으면 테스트나 빌드로 봅니다.

### 켜져 있는 서버의 오류

`ERROR` 로그, 예외, HTTP 상태 코드 400과 5xx를 찾습니다. 이 알림은 10초에 한 번만 뜨고, 연속 실패 횟수에는 들어가지 않습니다.

## 설치

아직 JetBrains Marketplace에 올리지 않아서 직접 빌드해 설치합니다. JDK 21이 필요합니다.

1. 플러그인 파일을 만듭니다.

   ```bash
   ./gradlew buildPlugin
   ```

2. IDE에서 `Settings > Plugins`를 열고, 톱니바퀴 메뉴에서 `Install Plugin from Disk...`를 고릅니다.
3. `build/distributions`에 생긴 zip 파일을 고릅니다.

## 쓰는 법

따로 설정할 것은 없습니다. 실패하면 알림이 뜨고, 알림의 버튼을 누르면 됩니다.

| 버튼 | 결과 |
|---|---|
| 오류 위치로 이동 | 실패한 줄 열기 |
| 실패한 테스트 보기 | 실패한 테스트 열기 |
| 다시 실행 | 실행, 빌드, 테스트를 다시 하기 |
| 잠시 끄기 | IDE를 다시 켤 때까지 서버 오류 알림 끄기 |

쓸 수 없는 버튼은 보이지 않습니다.

## 언어

IDE가 한국어면 한국어로, 그 외 언어면 영어로 나옵니다. 언어를 직접 고르려면 IDE 안의 터미널에 입력합니다.

```bash
error in english
```

```bash
error in korea
```

바로 다음 알림부터 바뀌고, IDE를 껐다 켜도 이어집니다.

- 명령을 찾을 수 없다고 나오면 터미널 탭을 새로 엽니다. 플러그인을 설치하기 전에 열어 둔 탭에서는 쓸 수 없습니다.
- WSL이나 IDE 밖의 터미널에서는 쓸 수 없습니다.

## 문구 바꾸기

모든 멘트는 [`roasts`](src/main/resources/roasts)(한국어)와 [`roasts/en`](src/main/resources/roasts/en)(영어)에 한 줄에 하나씩 있습니다.

```text
[조건] 멘트
[partial] {total}개 중 {failed}개 실패. 나머지 {passed}개는 아직 눈치를 못 챘습니다.
```

조건이 없는 줄은 언제나 쓰입니다. `{total}`, `{failed}`, `{passed}` 자리에는 테스트 개수가 들어갑니다.

| 파일 | 조건 |
|---|---|
| `test.txt` | `partial`(2개 이상 실패, 일부 통과), `all`(전부 실패), `one`(하나만 실패), `passed`(하나 이상 통과) |
| `console.txt` | `500` 같은 HTTP 상태 코드 |
| `streak.txt` | `3` 같은 연속 실패 횟수 |

고친 뒤 다시 빌드하면 반영됩니다.

## 개인정보

어떤 정보도 모으지 않고 네트워크에 연결하지도 않습니다. 콘솔 내용은 메모리에서만 검사하고 저장하지 않습니다. 저장하는 것은 고른 언어뿐입니다.

## 개발

| 명령 | 하는 일 |
|---|---|
| `./gradlew runIde` | 플러그인이 설치된 IDE 실행 |
| `./gradlew build` | 빌드와 테스트 |
| `./gradlew verifyPlugin` | IntelliJ IDEA 2025.3.4와의 호환성 검사 |

WebStorm과 2026.3.2까지의 버전은 GitHub Actions에서 함께 검사합니다.

코드는 `src/main/kotlin/com/ahin042/exitcoderoast`에 있습니다.

| 폴더 | 내용 |
|---|---|
| `listener` | 실행, 빌드, 테스트 실패 감지와 중복 제거 |
| `console` | 켜져 있는 서버의 콘솔 오류 찾기 |
| `location` | 출력에서 파일과 줄 찾기 |
| `message` | 멘트, 문구, 언어 |
| `streak` | 연속 실패 횟수 |
| `notify` | 알림 |
| `action` | 알림의 버튼 |
| `terminal` | `error` 명령 |

## 라이선스

[MIT](LICENSE)
