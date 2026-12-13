# 루틴도넛 개발 규칙

- 단일 앱 모듈을 유지하고 새 의존성 버전은 Gradle 버전 카탈로그에서 관리한다.
- 하루의 경계는 자정이다. 자정을 넘긴 일정 양쪽의 완료 키는 시작일을 사용한다. 반복이나 집계 규칙 변경에는 JVM 회귀 테스트를 추가한다.
- 위젯과 편집기는 PlanRepository.update에서 제공한 최신 목록에 변경을 적용한다. 기존 위젯의 Android 컴포넌트 이름과 저장된 색상 인덱스를 유지한다.
- Room 스키마를 바꾸면 기존 데이터의 이전 경로를 추가하고 기기에서 검증한다.
- 제출 전 ./gradlew testDebugUnitTest assembleDebug를 실행한다. 기기 테스트는 ./gradlew connectedDebugAndroidTest로 실행한다.
- 요청이 있을 때만 앱 버전을 변경한다. APK, AAB와 서명 키를 저장소에 올리지 않는다.
