# 루틴도넛 개발 가이드

[앱 소개와 화면 보기](../README.md)

## 빌드와 테스트

JDK 17, Android SDK 36, Build Tools 35.0.0을 준비합니다. Android Studio에서 저장소 루트를 열거나 루트 디렉터리에서 다음 명령을 실행합니다.

```sh
./gradlew testDebugUnitTest assembleDebug
```

디버그 APK는 `app/build/outputs/apk/debug/app-debug.apk`에 생성됩니다. [GitHub Actions](../.github/workflows/android.yml)에서도 단위 테스트와 디버그 빌드를 실행합니다. APK, AAB, 서명 키는 커밋하지 않습니다.

기기나 에뮬레이터를 연결하면 다음 명령으로 [데이터 이전 테스트](../app/src/androidTest/java/dev/routinedonut/ImportTest.kt)를 실행할 수 있습니다.

```sh
./gradlew connectedDebugAndroidTest
```

## 일정이 화면과 위젯에 반영되는 과정

단일 `app` 모듈에서 앱과 위젯이 일정 규칙과 저장소를 공유합니다.

1. [presentation](../app/src/main/java/dev/routinedonut/presentation)의 `PlannerViewModel`이 사용자 동작을 처리합니다. 편집 중인 입력값은 편집기가 관리합니다.
2. [domain](../app/src/main/java/dev/routinedonut/domain)에서 매주·격주 반복, 한 회차만 수정하기, 자정 분할과 월간 집계 규칙을 적용합니다.
3. [data](../app/src/main/java/dev/routinedonut/data)의 `RoomPlanRepository`는 트랜잭션 안에서 최신 목록을 읽고 변경된 행만 저장합니다. Room이 변경을 감지하면 `PlanRepository.plans`를 통해 새 목록이 전달됩니다.
4. Compose 화면은 `StateFlow`를 구독합니다. [widget](../app/src/main/java/dev/routinedonut/widget)은 같은 일정으로 도넛 이미지와 RemoteViews를 갱신하고, [notification](../app/src/main/java/dev/routinedonut/notification)은 다음 예약 시각을 계산합니다.

Hilt로 저장소를 주입합니다. 테마, 일정 색상, 공통 컴포넌트는 [designsystem](../app/src/main/java/dev/routinedonut/designsystem)에 있습니다. 의존성은 [버전 카탈로그](../gradle/libs.versions.toml)에서 관리합니다.

## 날짜와 반복 규칙

- 하루는 자정에 나뉩니다. 자정을 넘기는 일정은 두 날짜에 그리되 시작일을 기준으로 완료 상태를 공유하고 월간 집계에 한 번만 반영합니다.
- 격주는 처음 해당하는 요일이 포함된 주를 기준으로 계산합니다. 한 주는 월요일부터 일요일까지입니다.
- 반복 일정은 기본적으로 선택한 회차만 수정합니다. 전체 수정은 과거 기록에도 영향을 줍니다.
- 이전 버전의 SharedPreferences JSON과 완료 표식은 하나의 트랜잭션으로 가져옵니다. 실패하면 모두 롤백해 다음 실행에서 다시 시도합니다. 원본 JSON은 남겨 두고 이후 변경은 Room에만 기록합니다.

## 화면 크기와 탐색

Navigation 3로 화면을 전환합니다. Material 3 Adaptive의 창 너비에 따라 화면 구성이 바뀝니다.

| 창 너비 | 오늘 | 기록 | 탐색 |
| --- | --- | --- | --- |
| 600dp 미만 | 도넛 아래 일정 목록 | 달력에서 날짜 상세로 이동 | 하단 탭 |
| 600dp 이상 840dp 미만 | 도넛과 목록 좌우 배치 | 달력과 하루 시간표 좌우 배치 | 하단 탭 |
| 840dp 이상 | 도넛과 목록 좌우 배치 | 달력과 하루 시간표 좌우 배치 | 왼쪽 메뉴 |

좁은 화면에서는 기록 상세의 날짜 제목이나 뒤로가기로 달력에 돌아갑니다. 두 화면이 함께 보일 때 오른쪽 날짜 제목을 누르면 오늘로 이동합니다.

## 기기에서 확인할 항목

- 창 크기와 글자 크기를 바꾸며 날짜 선택, 편집 중인 입력값, 도넛 중앙의 일정 이름을 확인합니다.
- 도넛 탭, 길게 눌러 드래그, 날짜 스와이프, 목록 스크롤을 번갈아 사용합니다.
- Android 13 이상에서 첫 일정 저장 시 알림 권한 허용과 거절을 각각 확인합니다. 다시 알림은 일정의 남은 시간이 선택한 간격보다 길 때만 표시됩니다.
- 재부팅 후와 자정 전후에 위젯과 알림 상태를 확인합니다. 도넛의 시각 표시는 일정 전환, 체크, 앱 열기, 위젯 갱신 시 다시 그립니다. 카운트다운은 런처에서 처리합니다. 절전 상태에서는 갱신이나 알림이 늦어질 수 있습니다.
- 위젯을 줄이면 표시 행 수가 줄어들고 공간이 매우 좁으면 도넛만 남습니다. 기존 한 줄 위젯을 사용했다면 미니 도넛의 높이를 두 칸 이상으로 늘려 주세요.
