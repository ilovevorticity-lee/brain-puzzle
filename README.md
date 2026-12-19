# 🧩 두뇌 팡팡! 공간지각 놀이

5~6세 아이와 함께하는 **공간지각·패턴 추리 놀이** 웹/안드로이드 앱입니다.
한 판에 10문제를 풀면 100점 만점 점수와 등급이 나오고, 아이별 기록이 자동으로 쌓입니다.
모든 파일이 앱 안에 들어 있어 **인터넷 없이 오프라인으로 동작**합니다.
v1.1부터는 인터넷이 있을 때 GitHub Pages에서 새 화면을 자동으로 내려받는 **OTA(자동 업데이트)** 를 지원합니다. 자세한 구조는 아래 [자동 업데이트(OTA) 구조](#자동-업데이트ota-구조)를 참고하세요.

## 주요 기능

### 5개 놀이 영역
한 판(10문제)에 아래 5개 영역이 각각 2문제씩 나옵니다.

| 영역 | 내용 |
|---|---|
| 🔵 규칙·행렬 추리 | 색·모양 배열에서 반복 규칙을 찾아 빈칸에 들어갈 것을 고릅니다(3×3 행렬 추리 포함). |
| 🔴 쌓기나무 | 위에서 본 모양과 높이를 보고, 쌓은 나무가 모두 몇 개인지(보이지 않는 아래층 포함) 셉니다. |
| 🟣 돌려 찾기 | 제시된 도형을 시계 방향으로 돌렸을 때 같은 모양을 고릅니다. |
| 🟢 거울 대칭 | 좌우를 뒤집은(거울에 비친) 모양을 고릅니다. |
| 🟠 다른 그림 | 여러 그림 중 방향·모양이 다른 하나를 찾습니다. |

### 아이별 100점 점수 리포트
- **정답 1개 = 10점**, **힌트 1문제당 −3점** (최소 0점, 최대 100점)
- 점수에 따라 **S(90점~) · A(75점~) · B(55점~) · C** 등급 표시
- **첫째(6세) / 둘째(5세)** 버튼으로 아이별 기록을 따로 저장
  - 아이를 바꾸면 기본 난이도가 자동 선택됩니다(첫째=보통, 둘째=쉬움)
  - 아이별 **평균 점수·최고 점수·도전 횟수·최근 등급**
  - **5개 영역별 누적 정답률** 막대 그래프
  - **최근 점수 기록**(아이별 최근 20판: 날짜·난이도·정답 수·점수·걸린 시간)
  - 가장 약한 영역과 **추천 놀이** 안내
  - "이 아이 기록 초기화하기"(두 번 탭 확인)

### 난이도·편의 기능
- **난이도 3단계**: 쉬움(5세) / 보통(6세) / 어려움(도전!)
- 문제마다 **힌트(−3점)** 버튼과 정답 해설
- 정답 별 ⭐ 누적, 콘페티 효과, 효과음 켜기/끄기 버튼(Web Audio, 외부 음원 없음)
- 다크 모드 자동 지원(시스템 설정 따름), 세로 화면 최적화

> ※ 공식 IQ 검사가 아닌, 집에서 재미있게 발달 추이를 보는 놀이 종합 점수입니다.

## 폴더 구성

```
.
├── index.html                  웹 버전 (단일 HTML 파일, 외부 의존성 없음) — GitHub Pages OTA 배포본
├── version.json                OTA 콘텐츠 버전 정보 (숫자를 올리면 앱이 새 화면을 내려받음)
├── android/                    안드로이드 WebView 래퍼 소스
│   ├── AndroidManifest.xml     패키지·버전·액티비티 설정
│   ├── src/com/jeonggwan/brainpuzzle/MainActivity.java
│   ├── assets/index.html       앱에 내장되는 웹 화면
│   └── res/                    앱 이름·테마·런처 아이콘(5개 해상도)
├── releases/
│   ├── brain-puzzle-1.1.apk    서명된 안드로이드 설치 파일 (최신, OTA 지원)
│   └── brain-puzzle-1.0.apk    이전 버전 (v1.0)
├── assets/
│   └── icon.png                앱 아이콘 미리보기
└── .gitignore                  키스토어·빌드 산출물 제외 설정
```

## APK 정보

| 항목 | 값 |
|---|---|
| 앱 이름 | 두뇌 팡팡 |
| 패키지 | `com.jeonggwan.brainpuzzle` |
| 버전 | 1.1 (versionCode 2) |
| minSdk / targetSdk | 21 (Android 5.0+) / 34 |
| 실행 액티비티 | `com.jeonggwan.brainpuzzle.MainActivity` |
| 권한 | `android.permission.INTERNET` (OTA 업데이트 확인용) |
| 네트워크 | 오프라인에서도 그대로 동작하며, 인터넷이 있으면 GitHub Pages에서 새 화면을 백그라운드로 확인·내려받음 |
| 파일 크기 | 약 42KB (`releases/brain-puzzle-1.1.apk`) |

- 앱은 WebView 한 장으로 `android/assets/index.html`을 내장 자산(`https://appassets.androidplatform.net/assets/`)으로 불러와 실행합니다. 파일 직접 열기(`file://`)보다 localStorage·보안 정책에 안전한 방식이며, 외부 주소로의 이동은 차단됩니다.
- 점수·기록은 기기 안의 WebView **localStorage에만** 저장되며 서버로 전송하지 않습니다.
- APK는 자체 서명(개인 설치용)되어 있습니다. 기기에서 "출처를 알 수 없는 앱 설치"를 허용하면 바로 설치할 수 있습니다.

## 서명 키(키스토어) 제외 안내

- 앱 서명 키(`*.jks`, `*.keystore`)와 비밀번호는 보안상 **이 저장소에 포함하지 않았습니다**. `.gitignore`에도 등록되어 실수로 커밋되지 않도록 막아 두었습니다.
- `releases/brain-puzzle-1.0.apk`는 이미 서명이 끝난 설치본이라 그대로 설치할 수 있습니다.
- 다만 **같은 앱을 업데이트(덮어 설치)** 하려면 서명에 쓴 것과 **같은 키**가 필요합니다. 키는 저장소 밖 안전한 곳에 따로 보관하세요.

## 자동 업데이트(OTA) 구조

앱(v1.1 이상)은 `https://appassets.androidplatform.net/assets/index.html` 주소를 그대로 사용하므로 **localStorage에 저장된 점수·기록이 그대로 보존**됩니다. 그 주소에 대한 요청을 가로채서, 기기에 내려받아 둔 새 화면이 있으면 그것을 보여 주고 없으면 앱에 내장된 `android/assets/index.html`을 보여 줍니다.

1. 앱이 시작(`onCreate`)되거나 다시 앞으로 나올 때(`onResume`, 최소 60초 간격) 백그라운드 스레드에서 `https://ilovevorticity-lee.github.io/brain-puzzle/version.json?t=<시간>`을 읽습니다.
2. `version` 숫자가 기기 저장값(`brain_ota` SharedPreferences의 `content_version`, 기본 1)보다 **클 때만** `https://ilovevorticity-lee.github.io/brain-puzzle/index.html?t=<시간>`을 내려받습니다.
3. 크기 1024바이트 이상·`<html` 포함·`</html>` 포함을 확인한 뒤 `ota/index.html`로 교체하고 `content_version`을 새 숫자로 저장합니다. 실패하거나 오프라인이면 조용히 넘어가며 앱에는 아무 영향이 없습니다.
4. 교체에 성공하면 "새 버전으로 업데이트되었어요! 다음 화면부터 반영됩니다." 토스트를 띄웁니다(앱을 막 연 직후라면 곧바로 새로고침).

### 새 화면 배포하기 (version.json 숫자 올리기)

1. 바꿀 화면을 `index.html`과 `android/assets/index.html` **둘 다** 같은 내용으로 바꿉니다(새로 설치하는 사람도 최신 화면을 받도록).
2. `version.json`의 `"version"` 숫자를 기존보다 **1 크게** 올리고 `updatedAt`·`note`를 갱신합니다. (예: 1 → 2)
3. 커밋 후 `main` 브랜치에 push하면 GitHub Pages에 반영되고, 앱을 열 때 새 화면이 자동으로 내려옵니다.
4. 주의: `version.json`은 반드시 유효한 JSON이어야 하고, `index.html`은 1024바이트 이상이며 `<html`과 `</html>`을 포함해야 합니다. 숫자를 내리거나 같은 값으로 두면 업데이트되지 않습니다.

> GitHub 저장소의 **Settings → Pages**에서 Source가 `Deploy from a branch` / `main` / `/ (root)`로 설정되어 있어야 `https://ilovevorticity-lee.github.io/brain-puzzle/` 주소가 열립니다. 저장소가 비공개(Private)이면 Pages 무료 배포가 되지 않으니 Public이어야 합니다.

## 웹 버전 사용

`index.html`을 브라우저에서 열면 그대로 실행됩니다. PC·태블릿·휴대폰에서 별도 설치 없이 사용할 수 있습니다.
