<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="../images/ko/banner-dark.webp">
  <img src="../images/ko/banner-light.webp" alt="XGO | Android용 X 맞춤 설정" width="100%">
</picture>

[English](../../README.md) &ensp; [简体中文](README.zh-Hans.md) &ensp; [日本語](README.ja.md) &ensp; **한국어** &ensp; [Deutsch](README.de.md) &ensp; [Français](README.fr.md) &ensp; [العربية](README.ar.md)

<a href="https://github.com/EggFine/XGO/releases"><img src="../images/xgo.svg" alt="XGO Canary 0.6.0"></a>
<img src="../images/android.svg" alt="Android 13+">
<img src="../images/api.svg" alt="libxposed API 102">
<img src="../images/x.svg" alt="X 12.54.2-prod.01">

XGO는 Android용 X(Twitter)를 맞춤 설정하는 LSPosed 모듈입니다. 홈 피드, 하단 바, 사이드바, 검색 방식, 프로필 바로가기를 변경할 수 있습니다.

**[설치](#설치)** &emsp; [주요 기능](#주요-기능) &emsp; [자주 묻는 질문](#자주-묻는-질문) &emsp; [소스에서 빌드](#소스에서-빌드) &emsp; [의견 보내기](https://github.com/EggFine/XGO/issues/new)

</div>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="../images/ko/app-dark.webp">
  <img src="../images/ko/app-light.webp" alt="XGO 기능 목록과 하단 바 미리보기, 세 가지 검색 방식" width="100%">
</picture>

<sub>이미지는 XGO 설정의 미리보기입니다. X에서 제공하는 탭과 메뉴는 계정에 따라 다릅니다.</sub>

## 주요 기능

- **홈 피드** 두 열 보기, 카드로 읽기, 한 번에 한 게시물 보기를 선택하세요. 몰입 모드에서 상하로 게시물을, 좌우로 사진을 넘깁니다. 왼쪽 위 화살표는 상단 바를 전환하고 동영상 오른쪽 위 버튼은 설명과 동작 버튼을 숨기거나 표시합니다. 검은색 하단 바는 고정됩니다. X가 번역한 글은 원문으로 전환할 수 있습니다.
- **피드 필터** 기본 화면에서도 추천과 팔로잉을 따로 설정할 수 있습니다. 광고로 표시된 글, 재게시물, 인용, 답글, 링크 및 미디어 유형을 필터링합니다. 프리셋을 바꿔도 키워드, 계정, 도메인 및 예외 목록은 유지됩니다. 일시 중지와 초기화는 현재 피드에만 적용됩니다.
- **게시물 조작** 몰입 모드에서 버튼 순서와 표시 여부를 정하고 숫자, 답글 입력란, 프로필 사진을 따로 설정합니다. 자주 쓰는 설정 페이지를 상단에 고정할 수 있습니다.
- **미디어 저장** 홈의 공개 게시물에서 다운로드 아이콘을 눌러 사진 한 장, 전체 사진 또는 다운로드가 허용된 MP4를 선택합니다. Android가 `Download/XGO`에 저장합니다. 보호되거나 제한된 미디어는 제외합니다.
- **호환성 진단** 선택적으로 기능 인식 여부, 필터 적용 횟수 및 기본 표시로 돌아간 횟수를 확인합니다. 상태와 횟수만 담긴 보고서는 X 프로세스가 종료되면 사라집니다.
- **프로필 모음** 기능 화면에서 필터 목록을 포함한 설정을 이 기기에 최대 12개 저장하세요. 차이를 확인하고 원하는 항목만 적용할 수 있습니다. 다른 설정을 바꾸기 전에는 마지막 전환을 취소할 수 있습니다. 미리보기에서도 X 설정을 바꾸지 않고 프로필을 저장할 수 있습니다.
- **빠른 설정** 기능 화면 위쪽에 자주 쓰는 스위치를 추가하고 순서를 바꾸세요. 검색 결과에서도 직접 켜고 끌 수 있습니다.
- **읽기 설정** 사용자 지정 화면에서 글자 크기와 줄 간격을 미리 볼 수 있습니다. 왼손 모드는 몰입 화면의 버튼을 왼쪽으로 옮깁니다. X 기본 화면에는 영향을 주지 않습니다.
- **프로필 이전** 현재 설정이나 저장된 프로필을 암호화되지 않은 JSON 파일로 내보냅니다. 기본적으로 필터 목록은 제외됩니다. 가져오면 복사본만 추가되며 자동 적용되지 않습니다. 목록 없는 프로필을 적용해도 기기의 목록은 유지됩니다.
- **필터 테스트** 예시 글, 작성자, URL 또는 게시물 유형으로 두 피드의 표시 여부와 이유를 비교하세요. 입력한 내용은 메모리에만 유지됩니다.
- **하단 바** Grok 등 사용 가능한 탭을 숨기거나 순서를 바꾸고 게시 버튼을 가운데에 고정합니다. 읽지 않은 항목은 X 기본 표시, 점만 표시 또는 숨김 중에서 선택합니다.
- **사이드바** 각 메뉴의 표시 여부를 선택하세요. **주요 항목**만 남기거나 모든 항목을 한 번에 표시하거나 숨길 수도 있습니다.
- **나** 하단 바 맨 끝에 내 프로필을 여는 탭을 추가합니다. 사이드바에서 숨긴 메뉴도 프로필 정보 아래에 바로가기로 배치할 수 있습니다.
- **검색** 하단 바에 그대로 두거나 홈 상단으로 옮기세요. 검색을 누르면 어떤 화면이 열릴지도 고를 수 있습니다.

### 검색을 누르면 어떤 화면이 열리나요?

| 방식 | 표시되는 내용 |
| :--- | :--- |
| **트렌드** | 인기 주제가 있는 X 탐색 화면이 열립니다. 처음 설치할 때의 기본값입니다. |
| **검색 기록** | X의 기본 검색 화면에서 최근 검색어를 확인합니다. 기록이 있을 때만 표시됩니다. |
| **바로 검색** | 트렌드와 검색 기록 없이 빈 입력란이 열립니다. 검색을 실행하면 검색어가 X에 전달됩니다. |

검색창을 위로 옮기면 하단 검색 탭이 잠시 숨겨집니다. 다시 옮겨도 검색 방식은 유지됩니다. 바로 검색을 사용해도 기존 기록은 남아 있으며 X가 새 검색어를 저장할 수 있습니다.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="../images/ko/more-dark.webp">
  <img src="../images/ko/more-light.webp" alt="사이드바 메뉴 표시 설정과 내 프로필 바로가기, 변경 사항 목록" width="100%">
</picture>

### 숨긴 메뉴를 내 프로필에 추가하기

1. **기능 → 사이드바**에서 숨길 항목을 끕니다.
2. **기능 → 나**에서 **숨긴 메뉴 가져오기**를 누르거나 바로가기를 개별적으로 선택합니다. 바로가기를 추가하면 **나** 탭이 켜집니다.
3. X를 완전히 종료했다가 다시 열고 **나**를 누릅니다. 가져오기는 기존 바로가기를 유지하면서 숨긴 항목을 한 번만 추가합니다. 이후 두 목록을 따로 편집할 수 있습니다.

## 설치

**Android 13 이상**과 **libxposed API 102 및 원격 설정을 지원하는 LSPosed**가 필요합니다. 기준 버전은 **X `12.54.2-prod.01`**(`312542001`)입니다.

Canary 0.2.0부터 다른 버전에서도 기능별로 호환성을 자동 확인합니다. 대상을 찾지 못하거나 후보가 여러 개이면 해당 기능만 건너뛰고 설정은 유지합니다. `12.54.3-prod.01`(`312543001`) APK로 오프라인 검사를 마쳤으며 실제 기기에서 동작을 확인해야 합니다.

1. [Releases](https://github.com/EggFine/XGO/releases) 또는 [LSPosed 모듈 저장소](https://github.com/Xposed-Modules-Repo/com.eggfine.xgo/releases)에서 서명된 APK를 설치합니다. [디버그 빌드](#소스에서-빌드)와 서명이 다르므로 기존 설정을 기록한 후 디버그 빌드를 삭제하세요.
2. XGO를 켜고 적용 범위에서 X(`com.twitter.android`)만 선택한 다음 XGO를 다시 엽니다.
3. **기능**에서 설정을 바꿉니다. 연결 중에는 변경 사항이 자동으로 저장됩니다. X를 강제 종료하고 다시 열면 적용됩니다.

> [!TIP]
> **기능**에서 이름을 검색하면 해당 설정으로 이동할 수 있습니다. **변경 사항**에서 수정한 항목을 확인하세요. **초기화**를 누르면 각 카테고리에서는 해당 페이지가, **변경 사항**에서는 모든 기능 설정이 초기화됩니다.

## 자주 묻는 질문

<details>
<summary><b>설정이 적용되지 않아요</b></summary>

미리보기에서는 설정이 저장되지 않습니다. X 빌드 번호, 적용 범위, 프레임워크 연결과 원격 설정 지원 여부를 확인하세요. **로드됨**은 모듈이 X의 기본 프로세스에 로드되었다는 뜻입니다. X가 불안정하면 LSPosed에서 XGO를 끄고 X를 다시 시작하세요.

</details>

<details>
<summary><b>검색을 누르면 빈 입력란만 보여요</b></summary>

**기능 → 검색**에서 **검색 기록**을 선택하고 X를 다시 시작하세요. 사이드바의 **기록**은 별도 메뉴입니다. 기본 검색 화면을 열 수 없으면 재시도 안내가 표시되고 로그에 `history_unavailable`이 남습니다. XGO는 기록 목록을 읽거나 검색어를 기록하지 않습니다.

이전 버전에서 트렌드를 숨겼다면 업데이트 후에도 기존 동작이 유지됩니다. 상단 검색창은 **바로 검색**, 하단 탭은 **검색 기록**으로 설정됩니다. 이후에는 위치와 별개로 검색 방식을 바꿀 수 있습니다.

</details>

<details>
<summary><b>언어는 어디에서 바꾸나요?</b></summary>

**홈 → 화면 설정 → 언어**에서 7개 언어 중 하나를 고르거나 **시스템 설정 따르기**를 선택하세요. X 안의 바로가기와 안내 문구는 X의 언어 설정을 따릅니다.

</details>

<details>
<summary><b>하단 바를 바꾸면 어떤 동작을 사용할 수 있나요?</b></summary>

XGO가 버튼을 직접 그리는 구성에서도 읽지 않음 표시와 일반 탭의 누르기 및 길게 누르기가 유지됩니다. 이 구성에서는 스와이프로 탭 선택과 플로팅 버튼의 확장 메뉴를 사용할 수 없습니다.

</details>

## 소스에서 빌드

Android SDK Platform 37.2와 Gradle Wrapper에 맞는 JDK를 준비하세요. Windows에서는 `./gradlew` 대신 `gradlew.bat`를 사용합니다.

```sh
git clone --recurse-submodules https://github.com/EggFine/XGO.git
cd XGO
./gradlew -PshadowUiPath=vendor/shadow-ui :app:assembleDebug :app:testDebugUnitTest
```

빌드한 파일은 `app/build/outputs/apk/debug/app-debug.apk`에 있습니다. 이미 복제한 저장소라면 `git submodule update --init --recursive`로 하위 모듈을 받으세요. 위 명령은 저장소에 지정된 shadow-ui 버전을 사용합니다. 옵션을 생략하면 같은 상위 폴더의 `../shadow-ui`를 먼저 찾습니다.

<details>
<summary><b>호환성과 진단</b></summary>

위 X 빌드의 매니페스트와 메서드 시그니처를 정적으로 확인했습니다. 사이드바, 프로필 바로가기, 기본 검색은 로그인한 실제 기기에서 추가 확인이 필요합니다. [모듈 설정](../../app/src/main/resources/META-INF/xposed)은 적용 범위를 X로 제한합니다. XGO 설정 앱은 인터넷 권한을 요청하지 않습니다.

[XNavigation](../../app/src/main/java/com/eggfine/xgo/hook/XNavigation.kt)은 훅 등록 시 `navigation_installed`를 기록합니다. 하단 바는 `classic_rendered` 또는 `glass_rendered`, 상단 검색창은 `title_rendered`로 확인할 수 있습니다. [DrawerHooks](../../app/src/main/java/com/eggfine/xgo/hook/DrawerHooks.kt)는 사이드바 목록의 복사본을 필터링합니다.

LSPosed 로그에서 `compatibility_matched`는 새로 찾은 위치를, `feature_skipped`는 건너뛴 기능과 이유를 나타냅니다.

홈에서 **초기화 시간 측정**을 켜고 X를 다시 시작합니다. LSPosed 로그를 `XGO`로 필터링하세요. `event=application_created duration_us=…`에는 `XApplication.onCreate()` 실행 시간만 마이크로초 단위로 표시됩니다.

설정 정의는 [탐색 메뉴](../../app/src/main/java/com/eggfine/xgo/Navigation.kt)와 [메뉴 설정](../../app/src/main/java/com/eggfine/xgo/ModuleSettings.kt)을 참고하세요. 단위 테스트에서는 프로필과 검색 화면에 테스트 대역을 사용합니다.

</details>

## 프로젝트와 후원

XGO는 X와 제휴 관계가 없는 독립 프로젝트입니다. [shadow-ui](https://github.com/EggFine/shadow-ui), [Jetpack Compose](https://github.com/androidx/androidx), [libxposed](https://github.com/libxposed)를 사용합니다.

**정보 → XGO 후원**에서 WeChat Pay, Alipay, USDT를 선택할 수 있습니다. QR 코드를 `Pictures/XGO`에 저장하거나 바이낸스 ID를 복사할 수 있습니다. XGO는 직접 송금하지 않습니다.
