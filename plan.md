# plan.md
## Public Utility Usage & Billing Management System 상세 구현 계획

이 문서는 [`research.md`](/Users/ho/Desktop/project/PubManager/pub-manager/research.md)를 구현 기준으로 삼아, 실제 개발 시 어떤 순서와 방식으로 프로젝트를 완성할지 정리한 상세 계획 문서다.

포함 범위:
- 접근 방식 상세 설명
- 추천 패키지/파일 경로
- 구현 예시 코드 스니펫
- 기술 선택의 트레이드오프

문서 상태 기준:
- 이 문서는 최초 계획 문서였지만, 현재는 실제 구현 상태를 반영한 작업 기준 문서로 함께 사용한다.
- 아래 단계 중 `User/Auth -> UsageHistory -> RatePolicy -> Billing -> Payment -> Admin -> Batch` 는 구현 완료 상태다.
- `Swagger/OpenAPI` 도 구현 완료 상태다.
- 아직 미완료인 대표 항목은 일부 세분화 단위 테스트다.
- 테스트 프로필은 `application-test.yaml` 기반 H2 와 Spring Batch 메타 스키마 자동 생성 설정으로 운영된다.

## 0.1 지금 기준 다음 작업 후보

현재 코드는 문서상 "1단계부터 7단계까지 구현 완료" 상태다.  
그래서 다음 작업은 새로 만드는 것보다, 아래 둘 중 하나를 선택하는 방식이 현실적이다.

### 선택지 A. User/Auth 보강

목표:
- 인증 기본기를 더 안전하게 만든다.

우선순위:
1. `logout` API 추가 여부 결정
2. 초기 `ADMIN` 계정 준비 방식 결정
3. `INACTIVE`, `LOCKED` 상태 로그인 실패 테스트 추가
4. 세션 기반 프론트 연동 규칙 문서화

변경 후보 파일:
- `src/main/java/com/publicutility/manager/auth/controller/AuthController.java`
- `src/main/java/com/publicutility/manager/SecurityConfig.java`
- `src/test/java/com/publicutility/manager/auth/AuthIntegrationTest.java`
- 필요 시 `src/main/resources/application.yaml`

이 선택지가 맞는 경우:
- 로그인/권한 흐름을 먼저 단단하게 하고 싶을 때
- 초보자 기준으로 보안 흐름을 천천히 확정하고 싶을 때

### 선택지 B. 현재 구현 점검 후 다음 도메인 개선

목표:
- 이미 있는 `UsageHistory`, `RatePolicy`, `Billing`, `Payment` 를 하나씩 검토하며 부족한 점만 보강한다.

추천 시작 순서:
1. `UsageHistory`
2. `RatePolicy`
3. `Billing`

이 선택지가 맞는 경우:
- 큰 기능 틀은 이미 있다고 보고, 품질과 정책을 다듬고 싶을 때
- 실제 업무 흐름을 더 또렷하게 만들고 싶을 때

현재 추천:
- 다음 작업은 `Billing/Payment/Admin` 운영 규칙 정리로 잡는 것을 추천
- 이유: `User/Auth` 보강은 이미 반영되었고, 이제는 청구/납부/관리 규칙을 문서로 고정해야 구현 범위가 불어나지 않는다

## 0.3 승인 대기용 상세 계획: UsageHistory 점검 및 보강

이 섹션은 `User/Auth` 다음 후보로 `UsageHistory` 를 다룰 때 바로 검토할 수 있게 만든 문서다.  
아직 구현 승인 전이므로, 아래는 실제 코드 기준 계획안이다.

### 목표
- 사용량 등록과 조회 흐름을 더 안전하게 만든다.
- 이후 `Billing`, `Batch` 에 전달되는 입력 데이터 품질을 높인다.
- 초보자 기준으로 "어디까지 이미 되고, 무엇이 아직 없는지"를 명확히 한다.

### 현재 상태
- 관리자 등록 API는 있다.
- 사용자 본인 조회 API도 있다.
- 관리자 조회 API도 추가되었다.
- 중복 등록 방지는 서비스 + DB 제약으로 이중 처리된다.
- 수정은 `청구 전까지만` 가능하도록 반영되었다.
- 삭제 정책은 아직 없다.
- 조회는 리스트 전체 반환 방식이라 페이징이 없다.

### 문제 정의
1. 잘못 입력한 사용량을 정정할 공식 수단이 없다.
2. 관리자가 특정 사용자 사용량을 다시 점검하는 조회 기능이 약하다.
3. 사용량 데이터가 늘어나면 사용자 조회 응답이 길어질 수 있다.
4. 이 도메인은 청구와 배치의 입력값이라서 입력 품질이 중요하다.

### 접근 방식

#### 1. 정정 정책 먼저 결정

왜 먼저 필요한지:
- 사용량은 청구 계산의 기준 데이터다.
- 수정 허용 여부를 먼저 정하지 않으면 이후 청구 정합성이 흔들릴 수 있다.

선택지:
- A. 수정/삭제 금지, 잘못되면 새 달부터만 반영
- B. 청구 전까지만 수정 허용
- C. 수정은 허용하되 이력 저장

현재 추천:
- `청구 전까지만 수정 허용`

이유:
- 초보자 기준으로 구현 난이도가 과하지 않다.
- 실수 정정도 가능하고, 이미 청구된 데이터까지 함부로 바뀌는 문제도 막을 수 있다.

#### 2. 관리자 조회 API 추가 검토

목표:
- 관리자가 특정 사용자 또는 특정 월의 사용량을 다시 확인할 수 있게 한다.

후보 API:
- `GET /api/admin/usages?userId=...`
- `GET /api/admin/usages?yearMonth=...`
- `GET /api/admin/usages?userId=...&yearMonth=...`

기대 효과:
- 사용량 등록 후 즉시 검수 가능
- 청구 전 운영 확인이 쉬워짐

#### 3. 사용자 조회 범위 개선 검토

현재:
- `GET /api/user/usages` 는 전체 목록 또는 특정 월만 조회한다.

개선 후보:
- 최근 N건 제한
- 기간 조회
- 페이징 도입

현재 추천:
- 당장은 기간 조회 또는 페이징 중 하나만 선택
- 처음에는 페이징이 더 일반적이다

#### 4. 입력 데이터 보강 검토

후보 항목:
- 검침 메모
- 등록자 정보
- 수정 가능 시 수정 사유

주의점:
- 이 항목들은 데이터 모델 변경이므로 영향 범위를 먼저 따져야 한다.
- 지금 단계에서는 핵심 흐름을 해치지 않는 최소 변경이 좋다.

### 변경 후보 파일
- `src/main/java/com/publicutility/manager/usage/service/UsageService.java`
- `src/main/java/com/publicutility/manager/usage/controller/AdminUsageController.java`
- `src/main/java/com/publicutility/manager/usage/controller/UserUsageController.java`
- `src/main/java/com/publicutility/manager/usage/repository/UsageHistoryRepository.java`
- `src/main/java/com/publicutility/manager/usage/domain/UsageHistory.java`
- `src/main/java/com/publicutility/manager/usage/dto/UsageCreateRequest.java`
- `src/main/java/com/publicutility/manager/usage/dto/UsageResponse.java`
- 필요 시 새 DTO / 새 예외 / 새 테스트 파일

### 구현 결과
- 완료: 관리자 조회 API 추가
- 완료: 청구 전 사용량 수정 기능 추가
- 완료: 청구 후 사용량 수정 차단 예외 추가
- 완료: 관련 통합 테스트 추가
- 완료: `Billing`, `Batch` 회귀 포함 `./gradlew test` 통과

### 검증 방법
- 관리자 등록 성공
- 중복 등록 실패
- 일반 사용자 관리자 API 접근 실패
- 사용자 본인 조회 성공
- 새로 추가한 수정/조회 정책이 청구 전제와 충돌하지 않는지 확인

### 리스크
- 사용량 수정 허용 시 이미 청구된 데이터와 불일치가 생길 수 있다.
- 조회 기능을 너무 크게 늘리면 단순한 도메인이 빠르게 복잡해질 수 있다.
- 엔티티 필드 추가는 이후 `Billing`, `Batch`, 테스트 코드까지 영향이 퍼질 수 있다.

### 실제 반영 파일
- `src/main/java/com/publicutility/manager/usage/domain/UsageHistory.java`
- `src/main/java/com/publicutility/manager/usage/dto/UsageUpdateRequest.java`
- `src/main/java/com/publicutility/manager/usage/repository/UsageHistoryRepository.java`
- `src/main/java/com/publicutility/manager/usage/service/UsageService.java`
- `src/main/java/com/publicutility/manager/usage/controller/AdminUsageController.java`
- `src/main/java/com/publicutility/manager/common/exception/ErrorCode.java`
- `src/main/java/com/publicutility/manager/common/exception/BilledUsageCannotBeUpdatedException.java`
- `src/test/java/com/publicutility/manager/usage/UsageIntegrationTest.java`

## 0.4 승인 대기용 상세 계획: RatePolicy 점검 및 보강

이 섹션은 `UsageHistory` 다음 후보로 `RatePolicy` 를 다룰 때 바로 검토할 수 있게 만든 계획안이다.  
아직 구현 승인 전이므로, 아래는 실제 코드 기준 제안이다.

### 목표
- 청구에 쓰이는 정책 선택 규칙을 더 안전하게 만든다.
- 운영자가 정책을 등록할 때 실수할 여지를 줄인다.
- "현재 어떤 정책이 적용되는가"를 더 쉽게 확인할 수 있게 한다.

### 현재 상태
- 관리자 정책 등록 API가 있다.
- 관리자 정책 목록 조회 API가 있다.
- 청구 시 최신 활성 정책을 선택하는 로직이 있다.
- 하지만 중복 활성 정책 방지 규칙은 없다.
- 비활성화 전용 관리 기능도 없다.

### 문제 정의
1. 같은 발효일에 활성 정책이 여러 개 생겨도 현재는 막지 않는다.
2. 운영자가 정책을 바꾸려면 새 정책을 계속 추가해야 해서 관리 규칙이 흐릴 수 있다.
3. 현재 적용 후보 정책을 별도로 확인하는 API가 없다.

### 접근 방식

#### 1. 같은 발효일 활성 정책 중복 금지

왜 필요한지:
- 청구 계산 기준은 하나여야 이해하기 쉽다.
- 같은 날짜에 활성 정책이 둘 이상이면 운영자가 헷갈리기 쉽다.

추천 규칙:
- `active = true` 인 정책은 같은 `effectiveDate` 로 중복 생성 금지

#### 2. 정책 비활성화 API 추가

목표:
- 잘못 만든 정책이나 과거 정책을 운영에서 비활성화할 수 있게 한다.

후보 API:
- `PATCH /api/admin/policies/{policyId}/active`

주의점:
- 이미 과거 청구에 사용된 정책을 비활성화해도 기존 `billing.policy_id` 는 유지되므로 과거 계산 근거는 남는다.

#### 3. 현재 적용 정책 조회 API 추가

목표:
- "지금 기준으로 어떤 정책이 적용되는지" 바로 확인할 수 있게 한다.

후보 API:
- `GET /api/admin/policies/current?yearMonth=2026-07`

이유:
- 운영 검수와 디버깅이 쉬워진다.

### 변경 후보 파일
- `src/main/java/com/publicutility/manager/policy/domain/RatePolicy.java`
- `src/main/java/com/publicutility/manager/policy/service/RatePolicyService.java`
- `src/main/java/com/publicutility/manager/policy/controller/AdminRatePolicyController.java`
- `src/main/java/com/publicutility/manager/policy/repository/RatePolicyRepository.java`
- 필요 시 새 DTO / 새 예외 / 테스트 파일

### 단계별 구현 순서 제안
1. 활성 정책 중복 규칙 확정
2. 상태 변경 API 범위 확정
3. 현재 적용 정책 조회 API 범위 확정
4. 서비스/리포지토리 반영
5. 컨트롤러 반영
6. 통합 테스트 추가
7. `Billing` 선택 로직과 회귀 확인

### 검증 방법
- 관리자 정책 등록 성공
- 같은 발효일 활성 정책 중복 등록 실패
- 정책 비활성화 성공
- 특정 월 기준 현재 적용 정책 조회 성공
- 청구 생성 시 기대한 정책이 실제 선택되는지 확인

### 리스크
- 비활성화 정책 처리 규칙이 모호하면 운영자 입장에서 "왜 이 정책이 선택되지 않았는지" 이해하기 어려울 수 있다.
- 수정 API까지 한 번에 넣으면 범위가 급격히 커질 수 있다.
- 정책 중복 규칙을 DB 제약 없이 서비스에서만 막으면 동시성 구멍이 남을 수 있다.

## 0.5 승인 대기용 상세 계획: Billing / Payment / Admin 운영 규칙 정리

이 섹션은 다음 작업을 바로 시작할 수 있게 만드는 문서용 계획이다.  
아직 구현 승인 전이므로, 아래 내용은 실제 코드 기준 계획안이다.

### 목표
- 이미 구현된 청구와 납부 흐름의 운영 규칙을 명확히 한다.
- 초보자 기준으로 "지금 되는 것"과 "아직 안 되는 것"을 분리해서 이해하기 쉽게 만든다.
- 이후 기능 추가가 필요해질 때 범위를 작게 나눠 진행할 수 있게 한다.

### 현재 상태
- 수동 청구 생성 API와 청구 목록 조회 API가 있다.
- 사용자는 본인 청구 목록을 볼 수 있다.
- 사용자는 본인 청구에 대해 납부할 수 있다.
- 관리자는 전체 납부 목록을 보고 관리자 권한으로 납부 등록도 할 수 있다.
- 사용자 관리 쪽 Admin 기능은 목록 조회와 상태 변경까지만 있다.
- 통합 테스트는 청구, 납부, 관리자 사용자 관리를 각각 검증하고 있다.

### 문제 정의
1. 청구를 잘못 만들었을 때 취소 또는 재생성 규칙이 문서에 없다.
2. 환불/취소를 안 열고도 운영 가능한지 문서로 더 명확히 고정할 필요가 있다.
3. 부분 납부를 허용하지 않는 현재 정책이 문서로 확정되어 있지 않다.
4. 관리자 운영 기능이 도메인별로 흩어져 있어서 무엇을 어디서 관리하는지 초보자에게 바로 보이지 않는다.
5. 관리자 조회 API는 사용자만 페이징이고, 청구/납부 쪽은 전체 목록 중심이라 운영 화면 기준이 아직 약하다.

### 접근 방식

#### 1. Billing 운영 규칙 먼저 고정

무엇을 정리하는지:
- 수동 청구 생성 후 수정/취소/재생성 가능 여부를 문서에 명확히 적는다.

현재 추천:
- 당장은 `청구 생성 후 수정/취소 API는 만들지 않고`, 잘못 생성된 청구는 운영 정책으로만 관리
- 이유: 청구 취소를 넣으면 납부, 배치, 회계 정합성까지 함께 설계해야 해서 범위가 커진다

문서 반영 대상:
- `research.md`
- `plan.md`

#### 2. Payment 규칙 명확화

무엇을 정리하는지:
- 현재 결제 모델이 "청구 1건당 1회 완납" 임을 문서로 고정한다.
- 환불, 납부 취소, 부분 납부를 당분간 열지 않는다고 명확히 적는다.

현재 추천:
- 완료: `paidAmount == billing.totalAmount` 검증 추가
- 부분 납부, 환불, 취소는 지금 단계에서는 보류
- 재검토 조건: 실제 요구사항이 생기고, `BillingStatus` 와 관리자 정정 흐름까지 함께 설계할 준비가 되었을 때만 별도 phase 로 연다

왜 이 방향이 좋은지:
- 현재 구조를 크게 흔들지 않는다.
- 초보자 기준으로 규칙이 단순하다.
- 테스트 범위도 작게 가져갈 수 있다.

#### 3. Admin 기능 정리 방식 통일

무엇을 정리하는지:
- 관리자 기능을 "별도 admin 패키지 하나에 몰 것인지", "도메인별 admin 컨트롤러를 유지할 것인지" 문서로 설명한다.

현재 추천:
- 코드 구조는 지금처럼 도메인별 admin 컨트롤러 유지
- 대신 문서에서는 "관리자 기능 묶음" 관점으로 다시 정리

이유:
- 현재 구현과 맞고 변경 범위가 없다.
- 초보자도 문서만 보면 어디를 읽어야 하는지 찾기 쉬워진다.

#### 4. 관리자 조회 API 우선순위 정리

무엇을 정리하는지:
- 관리자 화면에서 실제로 자주 볼 목록부터 다시 정리한다.
- 사용자, 사용량, 정책, 청구, 납부 중 무엇에 먼저 조건 검색이나 페이징이 필요한지 순서를 정한다.

현재 코드 기준 판단:
- `users` 는 이미 페이징이 있다.
- `usages` 는 `userId`, `yearMonth` 조건 조회가 있다.
- `policies` 는 전체 목록 + 현재 적용 정책 조회가 있다.
- `billings`, `payments` 는 전체 목록만 있어서 운영 관점에서 가장 먼저 보강 후보가 된다.

현재 추천:
1. 다음 구현 후보는 `GET /api/admin/billings` 조건 검색부터 검토
2. 그다음 `GET /api/admin/payments` 조건 검색 검토
3. 페이징은 바로 전면 적용하지 말고, 먼저 운영에 필요한 필터 항목을 고정

이유:
- 청구와 납부는 운영자가 가장 자주 확인하는 목록이다.
- `users`, `usages`, `policies` 는 이미 최소한의 조회 기준이 있다.
- 범위를 작게 잡아야 초보자도 흐름을 따라가기 쉽다.

### 변경 후보 파일
- `research.md`
- `plan.md`
- 다음 구현 단계로 이어질 경우:
- `src/main/java/com/publicutility/manager/payment/service/PaymentService.java`
- `src/test/java/com/publicutility/manager/payment/PaymentIntegrationTest.java`
- 필요 시 `src/main/java/com/publicutility/manager/billing/service/BillingService.java`

### 다음 구현 후보
1. 완료: `paidAmount` 와 청구 금액 일치 검증 추가
2. 완료: 납부 취소/환불/부분 납부는 보류 정책으로 문서 확정
3. 관리자 조회 API 확장 필요 여부 문서 정리 완료
4. 완료: `GET /api/admin/billings` 에 `userId`, `yearMonth`, `status` 조건 검색 추가
5. 완료: `GET /api/admin/payments` 에 `userId`, `billingId`, `startDate`, `endDate` 조건 검색 추가
6. 완료: `GET /api/admin/billings`, `GET /api/admin/payments` 를 `Page` 응답으로 전환
7. 다음 구현 후보: `GET /api/admin/usages` 또는 `GET /api/admin/policies` 페이징 필요 여부 검토
8. 청구 취소/재계산은 별도 phase 로 분리

### 검증 방법
- 청구 생성 후 목록 조회가 계속 정상 동작하는지 확인
- 본인 청구만 납부 가능 규칙 유지 확인
- 중복 납부 차단 확인
- 완료: `paidAmount` 정상/실패 케이스를 통합 테스트로 확인
- 문서 기준으로 관리자 조회 API 우선순위가 실제 코드와 맞는지 컨트롤러/서비스 기준 재확인
- 완료: `BillingIntegrationTest` 에 관리자 청구 조건 검색 케이스 추가 및 통과 확인
- 완료: `PaymentIntegrationTest` 에 관리자 납부 조건 검색 케이스 추가 및 통과 확인
- 완료: 관리자 청구/납부 조회 API의 페이징 응답 전환 후 관련 통합 테스트 통과 확인

### 리스크
- 청구 취소를 너무 빨리 넣으면 배치와 납부 정합성까지 한 번에 복잡해진다.
- 부분 납부를 열면 `Billing` 상태 모델부터 다시 설계해야 한다.
- 환불/취소를 성급히 열면 관리자 정정 권한, 이력 보존, 회계 정합성까지 함께 설계해야 한다.
- 관리자 조회 API를 한 번에 전부 손보면 DTO, repository, 테스트까지 변경 범위가 커진다.
- 문서 없이 규칙만 코드에 넣으면 나중에 왜 그렇게 했는지 설명하기 어려워진다.

## 0.2 승인 대기용 상세 계획: User/Auth 보강

이 섹션은 다음 구현 후보를 바로 시작할 수 있게 만드는 상세 계획이다.  
아직 구현 승인 전이므로, 아래 내용은 "문서 기준 합의안"으로 본다.

### 목표
- 인증 흐름을 초보자도 이해하기 쉽게 정리한다.
- 운영 시작 시 필요한 관리자 계정 준비 문제를 해결한다.
- 세션 기반 인증의 빠진 기본 기능을 보강한다.
- 상태 기반 로그인 제한이 실제로 잘 동작하는지 테스트로 고정한다.

### 현재 상태
- 회원가입, 로그인, 내 정보 조회는 이미 동작한다.
- 보안 경로 규칙도 이미 적용되어 있다.
- `logout` API 가 추가되었다.
- `ADMIN` 계정은 공개 회원가입으로 만들 수 없다.
- 초기 관리자 계정 자동 생성 방식이 환경 변수 기반으로 추가되었다.
- `INACTIVE`, `LOCKED` 계정 로그인 실패 테스트도 추가되었다.

### 문제 정의
1. 사용자가 로그인한 뒤 세션을 명시적으로 끊는 기능이 없다.
2. 첫 관리자 계정을 어떻게 만들지 현재 코드와 문서에서 명확하지 않다.
3. 계정 상태 제한이 실제로 안전한지 테스트가 약하다.
4. 프론트가 세션 기반 인증을 사용할 때 필요한 규칙이 문서에 충분히 드러나지 않는다.

### 접근 방식

#### 1. `logout` API 추가

무엇을 바꾸는지:
- `POST /api/auth/logout` 엔드포인트를 추가한다.

왜 필요한지:
- 세션 기반 인증에서는 로그아웃이 기본 기능이다.
- 초보자 기준에서도 "로그인 했으면 로그아웃도 있어야 한다"가 자연스럽다.

예상 변경 파일:
- `src/main/java/com/publicutility/manager/auth/controller/AuthController.java`
- 필요 시 `src/main/java/com/publicutility/manager/SecurityConfig.java`

예상 흐름:
1. 현재 요청의 세션이 있으면 무효화
2. `SecurityContextHolder.clearContext()` 호출
3. 공통 응답 `ApiResponse.ok(...)` 반환

코드 스니펫 예시:
```java
@PostMapping("/logout")
public ApiResponse<String> logout(HttpServletRequest request) {
    HttpSession session = request.getSession(false);
    if (session != null) {
        session.invalidate();
    }
    SecurityContextHolder.clearContext();
    return ApiResponse.ok("logged out");
}
```

트레이드오프:
- 장점: 세션 구조가 완결된다.
- 단점: 매우 작은 기능이지만 테스트와 문서까지 같이 맞춰야 한다.

#### 2. 초기 `ADMIN` 계정 준비 방식 정리

무엇을 바꾸는지:
- 공개 회원가입과 별도로 초기 관리자 계정을 준비하는 방식을 정한다.

추천 방향:
- 1차는 "개발/운영 초기 데이터 시드" 방식
- 즉, 애플리케이션 시작 시점 또는 별도 초기화 코드에서 관리자 계정을 한 번만 만든다.

왜 이 방향이 좋은지:
- 공개 API 로 관리자 가입을 열어두면 위험하다.
- 별도 관리자 생성 API 를 너무 빨리 만들면 보안 범위를 키우게 된다.
- 초보자 기준으로도 가장 이해하기 쉽다.

변경 후보 파일:
- `src/main/resources/application.yaml`
- 새 파일 후보: `src/main/java/com/publicutility/manager/user/config/AdminDataInitializer.java`
- 필요 시 `src/main/java/com/publicutility/manager/user/repository/UserRepository.java`

주의점:
- 운영 환경에서 관리자 계정 비밀번호를 코드에 하드코딩하면 안 된다.
- 환경 변수 또는 별도 설정값 사용이 필요하다.
- 이미 같은 `loginId` 가 있으면 중복 생성하지 않도록 해야 한다.

대안 비교:
- 대안 A: DB에 직접 관리자 insert
  - 가장 단순하지만, 애플리케이션 기준 관리가 약하다.
- 대안 B: 초기화 코드에서 자동 생성
  - 현재 프로젝트에는 가장 맞는다.
- 대안 C: 별도 관리자 생성 API
  - 지금 단계에서는 범위를 넓히므로 보류가 낫다.

#### 3. 상태별 로그인 실패 테스트 추가

무엇을 바꾸는지:
- `INACTIVE`, `LOCKED` 사용자로 로그인 시 실패하는 테스트를 추가한다.

왜 필요한지:
- 현재 로직은 `LoginUser.isEnabled()`, `isAccountNonLocked()` 에 의존한다.
- 이런 보안 규칙은 동작만 믿지 말고 테스트로 묶어 두는 것이 안전하다.

변경 파일:
- `src/test/java/com/publicutility/manager/auth/AuthIntegrationTest.java`

검증할 항목:
- `ACTIVE` 는 로그인 성공
- `INACTIVE` 는 로그인 실패
- `LOCKED` 는 로그인 실패
- 실패 시 401 또는 의도한 에러 응답 구조 유지

코드 스니펫 예시:
```java
@Test
void lockedUserCannotLogin() throws Exception {
    saveUser("locked-user", UserRole.USER, UserStatus.LOCKED);

    mockMvc.perform(post("/api/auth/login")
            .contentType("application/json")
            .content(objectMapper.writeValueAsString(new LoginRequest("locked-user", "password123"))))
        .andExpect(status().isUnauthorized());
}
```

#### 4. 세션 기반 프론트 연동 규칙 문서화

무엇을 바꾸는지:
- 세션 인증을 쓰는 프론트 요청 규칙을 문서에 명확히 남긴다.

핵심 내용:
- 로그인 요청 후 브라우저가 세션 쿠키를 유지해야 한다.
- 프론트 fetch/axios 요청은 쿠키 포함 옵션이 필요하다.
- 로컬 개발 시 CORS 또는 프론트-백 분리 여부에 따라 추가 설정이 필요할 수 있다.

문서 반영 파일:
- `research.md`
- `plan.md`

### 구현 결과
- 완료: `POST /api/auth/logout` 추가
- 완료: 환경 변수 기반 초기 `ADMIN` 계정 자동 생성 추가
- 완료: `INACTIVE`, `LOCKED` 로그인 실패 테스트 추가
- 완료: 로그아웃 후 세션 무효화 테스트 추가
- 완료: `./gradlew test` 통과

### 검증 방법
- `POST /api/auth/login` 성공 확인
- `GET /api/user/me` 세션 유지 확인
- `POST /api/auth/logout` 후 동일 세션으로 `/api/user/me` 접근 실패 확인
- `INACTIVE`, `LOCKED` 로그인 실패 확인
- 초기 관리자 계정 생성 로직 중복 생성 방지 확인

### 리스크
- 초기 관리자 자동 생성 로직은 운영 환경 변수 설계가 부실하면 보안 리스크가 생긴다.
- 로그아웃 처리 시 세션만 지우고 컨텍스트 정리가 빠지면 요청 간 오해가 생길 수 있다.
- 상태 기반 실패 테스트는 Spring Security 예외 흐름과 응답 포맷 차이를 먼저 확인해야 한다.

### 승인 후 실제 변경 대상 예상 파일
- `src/main/java/com/publicutility/manager/auth/controller/AuthController.java`
- `src/main/java/com/publicutility/manager/SecurityConfig.java`
- `src/test/java/com/publicutility/manager/auth/AuthIntegrationTest.java`
- 새 파일 가능: `src/main/java/com/publicutility/manager/user/config/AdminDataInitializer.java`
- 필요 시 `src/main/resources/application.yaml`

### 실제 반영 파일
- `src/main/java/com/publicutility/manager/auth/controller/AuthController.java`
- `src/main/java/com/publicutility/manager/SecurityConfig.java`
- `src/main/java/com/publicutility/manager/common/exception/ErrorCode.java`
- `src/main/java/com/publicutility/manager/common/exception/GlobalExceptionHandler.java`
- `src/main/java/com/publicutility/manager/user/config/AdminDataInitializer.java`
- `src/main/resources/application.yaml`
- `src/test/java/com/publicutility/manager/auth/AuthIntegrationTest.java`

---

## 1. 구현 방향

이 프로젝트는 한 번에 모든 기능을 넣기보다, 아래 순서로 점진적으로 완성하는 것이 안전하다.

1. 공통 기반을 먼저 만든다.
2. 인증/인가와 사용자 도메인을 먼저 안정화한다.
3. 사용량, 요금 정책, 청구, 납부를 순서대로 붙인다.
4. 마지막에 배치와 품질 강화를 추가한다.

핵심 이유:
- 업무 흐름의 시작점은 `User` 와 인증이다.
- `Billing` 은 `UsageHistory` 와 `RatePolicy` 가 없으면 만들 수 없다.
- `Payment` 는 `Billing` 이 먼저 있어야 한다.
- `Batch` 는 수동 정산 로직이 검증된 뒤에 붙여야 디버깅이 쉽다.

---

## 2. 추천 패키지 구조

`research.md` 의 기능별 분리를 유지하되, 현재 실제 패키지명에 맞춰 `com.publicutility.manager` 기준으로 구성한다.
아래 구조는 "추천 구조 + 현재 구현 상태"를 함께 반영한다.

```text
src/main/java/com/publicutility/manager
 ┣ admin
 ┃ ┗ service
 ┣ auth
 ┃ ┣ controller
 ┃ ┣ dto
 ┃ ┣ security
 ┃ ┗ service
 ┣ batch
 ┃ ┣ billing
 ┃ ┗ common
 ┣ billing
 ┃ ┣ controller
 ┃ ┣ domain
 ┃ ┣ dto
 ┃ ┣ repository
 ┃ ┗ service
 ┣ common
 ┃ ┣ config
 ┃ ┣ domain
 ┃ ┣ exception
 ┃ ┗ response
 ┣ payment
 ┃ ┣ controller
 ┃ ┣ domain
 ┃ ┣ dto
 ┃ ┣ repository
 ┃ ┗ service
 ┣ policy
 ┃ ┣ controller
 ┃ ┣ domain
 ┃ ┣ dto
 ┃ ┣ repository
 ┃ ┗ service
 ┣ usage
 ┃ ┣ controller
 ┃ ┣ domain
 ┃ ┣ dto
 ┃ ┣ repository
 ┃ ┗ service
 ┣ user
 ┃ ┣ controller
 ┃ ┣ domain
 ┃ ┣ dto
 ┃ ┗ repository
 ┣ PubManagerApplication.java
 ┗ SecurityConfig.java
```

배치 패키지는 초기에 `reader`, `processor`, `writer` 로 단순 분리해도 되지만, 이 프로젝트는 이후 `미납 알림 배치`, `통계 집계 배치` 같은 잡이 늘어날 가능성이 있다. 그래서 실제 구현도 기술 역할별 분리보다 `Job` 단위 분리를 우선했다.

---

## 3. 선행 작업

이 문서의 "구현 단계"는 요청한 순서인
`User/Auth -> UsageHistory -> RatePolicy -> Billing -> Payment -> Admin -> Batch -> Test`
를 기준으로 잡는다.

다만 실제 개발에 들어가기 전에, 아래 공통 기반은 먼저 짧게 세팅해 두는 편이 안전하다.

## 3.1 공통 기반 세팅

### 목표
- 공통 응답 포맷
- 전역 예외 처리
- JPA Auditing
- enum / base entity 준비

### 생성 대상 파일
- `src/main/java/com/publicutility/manager/common/response/ApiResponse.java`
- `src/main/java/com/publicutility/manager/common/exception/ErrorCode.java`
- `src/main/java/com/publicutility/manager/common/exception/BusinessException.java`
- `src/main/java/com/publicutility/manager/common/exception/GlobalExceptionHandler.java`
- `src/main/java/com/publicutility/manager/common/config/JpaAuditConfig.java`
- `src/main/java/com/publicutility/manager/common/domain/BaseTimeEntity.java`

### 접근 방식
- 모든 API 응답 형식을 통일해 이후 Swagger, 예외 처리, 프론트 연결을 쉽게 만든다.
- 엔티티 생성/수정 시간을 공통 부모 클래스로 분리한다.
- 예외는 `RuntimeException` 을 직접 던지지 말고, 의미 있는 커스텀 예외로 감싼다.

### 코드 스니펫
```java
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseTimeEntity {

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;
}
```

```java
public record ApiResponse<T>(
    boolean success,
    T data,
    String message
) {
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null);
    }
}
```

### 트레이드오프
- 장점: 초반에 표준을 잡아 두면 이후 코드가 훨씬 정리된다.
- 단점: 바로 기능 구현에 들어가는 것보다 초기 세팅 시간이 더 든다.

---

## 4. 단계별 구현 계획

## 4.1 1단계: User/Auth

### 상태
- 완료

### 목표
- 회원가입
- 로그인
- 사용자 권한 분리
- 비밀번호 암호화

### 생성 대상 파일
- `src/main/java/com/publicutility/manager/user/domain/User.java`
- `src/main/java/com/publicutility/manager/user/domain/UserRole.java`
- `src/main/java/com/publicutility/manager/user/domain/UserStatus.java`
- `src/main/java/com/publicutility/manager/user/repository/UserRepository.java`
- `src/main/java/com/publicutility/manager/auth/dto/SignUpRequest.java`
- `src/main/java/com/publicutility/manager/auth/dto/LoginRequest.java`
- `src/main/java/com/publicutility/manager/auth/dto/AuthResponse.java`
- `src/main/java/com/publicutility/manager/auth/service/AuthService.java`
- `src/main/java/com/publicutility/manager/auth/controller/AuthController.java`
- `src/main/java/com/publicutility/manager/auth/security/CustomUserDetailsService.java`
- `src/main/java/com/publicutility/manager/auth/security/LoginUser.java`

### 접근 방식
- 초기 구현은 세션 기반 인증이 가장 단순하다.
- JWT 는 확장 시점에 붙인다.
- `User` 엔티티에 비밀번호, 권한, 상태를 같이 둔다.
- 비밀번호는 반드시 `BCryptPasswordEncoder` 로 저장한다.

### 코드 스니펫
```java
@Entity
@Table(name = "users")
public class User extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long userId;

    @Column(nullable = false, unique = true, length = 50)
    private String loginId;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserStatus status;
}
```

```java
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByLoginId(String loginId);
    boolean existsByLoginId(String loginId);
}
```

```java
@Service
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public Long signUp(SignUpRequest request) {
        if (userRepository.existsByLoginId(request.loginId())) {
            throw new DuplicateLoginIdException();
        }

        User user = User.builder()
            .loginId(request.loginId())
            .password(passwordEncoder.encode(request.password()))
            .name(request.name())
            .role(UserRole.USER)
            .status(UserStatus.ACTIVE)
            .build();

        return userRepository.save(user).getUserId();
    }
}
```

### 트레이드오프
- 세션 방식 장점: 구현이 단순하고 Spring Security 기본 흐름과 잘 맞는다.
- 세션 방식 단점: 프론트와 완전 분리된 API 서버 구조로 확장할 때 JWT 보다 불편할 수 있다.
- JWT 장점: SPA, 모바일, 외부 연동에 유리하다.
- JWT 단점: 초보자에게는 구조가 더 복잡하고 초기 구현 비용이 높다.

### 구현 반영 메모
- `users` 테이블 기반 `User`, `UserRole`, `UserStatus` 를 추가했다.
- 회원가입 `POST /api/auth/signup`, 로그인 `POST /api/auth/login`, 내 정보 조회 `GET /api/user/me` 를 구현했다.
- 세션 기반 인증과 `BCryptPasswordEncoder` 를 적용했다.
- 공통 응답/예외 처리와 테스트용 `application-test.yaml` 도 같이 반영했다.
- 현재 확인 기준 추가 메모:
  - `AuthController` 는 로그인 성공 후 `SecurityContextRepository` 에 세션 저장까지 직접 처리한다.
  - `LoginUser` 에서 `ACTIVE` 여부와 `LOCKED` 여부가 실제 로그인 가능 여부에 반영된다.
  - 공개 회원가입만으로는 `ADMIN` 계정을 만들 수 없어서, 운영 시작 전 관리자 계정 준비 방식이 별도로 필요하다.

---

## 4.2 User/Auth 단계에서 같이 반영할 Security 구성

### 상태
- 완료

### 목표
- 인증/인가 정책 반영
- 공개 API / 사용자 API / 관리자 API 구분

### 수정 대상 파일
- `src/main/java/com/publicutility/manager/SecurityConfig.java`

### 접근 방식
- 초기 `permitAll` 설정은 개발 편의용이다.
- 실제 구현 단계에서는 아래 경로 규칙으로 변경한다.
  - `/api/auth/**` -> permitAll
  - `/api/user/**` -> `USER`, `ADMIN`
  - `/api/admin/**` -> `ADMIN`

### 코드 스니펫
```java
http
    .authorizeHttpRequests(auth -> auth
        .requestMatchers("/api/auth/**").permitAll()
        .requestMatchers("/api/admin/**").hasRole("ADMIN")
        .requestMatchers("/api/user/**").hasAnyRole("USER", "ADMIN")
        .anyRequest().authenticated()
    )
    .formLogin(AbstractHttpConfigurer::disable)
    .httpBasic(AbstractHttpConfigurer::disable);
```

### 트레이드오프
- URL 기준 권한 제어 장점: 이해하기 쉽고 빠르게 적용 가능하다.
- 단점: 세밀한 권한 체크는 서비스 레이어나 메서드 보안이 추가로 필요할 수 있다.

### 구현 반영 메모
- `SecurityConfig.java` 에서 `/api/auth/signup`, `/api/auth/login` 은 공개로 두고 `/api/user/**` 는 인증 필요로 변경했다.
- 현재는 1단계 범위만 구현했기 때문에 `/api/admin/**` 규칙도 미리 반영해 두었다.
- Swagger 경로 `/swagger-ui/**`, `/v3/api-docs/**` 도 공개로 열려 있다.
- 예외 응답은 인증 실패 시 401, 권한 부족 시 403 으로 내려간다.

---

## 4.3 2단계: UsageHistory

### 상태
- 완료

### 목표
- 관리자 사용량 등록
- 사용자 본인 사용량 조회
- 중복 등록 방지

### 생성 대상 파일
- `src/main/java/com/publicutility/manager/usage/domain/UsageHistory.java`
- `src/main/java/com/publicutility/manager/usage/repository/UsageHistoryRepository.java`
- `src/main/java/com/publicutility/manager/usage/dto/UsageCreateRequest.java`
- `src/main/java/com/publicutility/manager/usage/dto/UsageResponse.java`
- `src/main/java/com/publicutility/manager/usage/service/UsageService.java`
- `src/main/java/com/publicutility/manager/usage/controller/AdminUsageController.java`
- `src/main/java/com/publicutility/manager/usage/controller/UserUsageController.java`

### 접근 방식
- `yearMonth` 는 문자열보다 `YearMonth` 를 쓰고 싶어질 수 있지만, JPA 기본 매핑과 직렬화가 번거로울 수 있다.
- 초반에는 `String` 으로 두되, 형식은 `yyyy-MM` 으로 검증한다.
- DB 에는 `user_id + year_month` 유니크 제약을 걸어 중복을 이중 방어한다.

### 코드 스니펫
```java
@Entity
@Table(
    name = "usage_history",
    uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "year_month"})
)
public class UsageHistory extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long usageId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "year_month", nullable = false, length = 7)
    private String yearMonth;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal usageAmount;
}
```

```java
public interface UsageHistoryRepository extends JpaRepository<UsageHistory, Long> {
    boolean existsByUser_UserIdAndYearMonth(Long userId, String yearMonth);
    List<UsageHistory> findByUser_UserIdAndYearMonth(Long userId, String yearMonth);
}
```

### 트레이드오프
- `String yearMonth`
  - 장점: 구현이 단순하다.
  - 단점: 형식 검증을 실수하면 데이터 정합성이 흔들릴 수 있다.
- `YearMonth converter`
  - 장점: 타입 안정성이 좋다.
  - 단점: 초반 구현 복잡도가 올라간다.

### 구현 반영 메모
- `UsageHistory` 엔티티와 `UsageHistoryRepository` 를 추가했다.
- 관리자 사용량 등록 `POST /api/admin/usages` 를 구현했다.
- 사용자 본인 사용량 조회 `GET /api/user/usages` 를 구현했다.
- `user_id + year_month` 중복 등록은 서비스 검증과 DB 유니크 제약으로 함께 방어했다.

---

## 4.4 3단계: RatePolicy

### 상태
- 완료

### 목표
- 요금 정책 등록/조회
- 적용 시작일 기준 정책 선택

### 생성 대상 파일
- `src/main/java/com/publicutility/manager/policy/domain/RatePolicy.java`
- `src/main/java/com/publicutility/manager/policy/repository/RatePolicyRepository.java`
- `src/main/java/com/publicutility/manager/policy/dto/RatePolicyCreateRequest.java`
- `src/main/java/com/publicutility/manager/policy/dto/RatePolicyResponse.java`
- `src/main/java/com/publicutility/manager/policy/service/RatePolicyService.java`
- `src/main/java/com/publicutility/manager/policy/controller/AdminRatePolicyController.java`

### 접근 방식
- 정책은 수정 덮어쓰기보다 "새 정책 추가 + 활성화" 방식이 안전하다.
- 적용 시점이 중요하므로 `effectiveDate` 기준으로 최신 정책을 조회한다.

### 코드 스니펫
```java
@Entity
@Table(name = "rate_policy")
public class RatePolicy extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long policyId;

    @Column(nullable = false)
    private String policyName;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal baseRate;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal unitRate;

    @Column(nullable = false)
    private LocalDate effectiveDate;

    @Column(nullable = false)
    private boolean active;
}
```

```java
public interface RatePolicyRepository extends JpaRepository<RatePolicy, Long> {
    Optional<RatePolicy> findFirstByActiveTrueAndEffectiveDateLessThanEqualOrderByEffectiveDateDesc(LocalDate date);
}
```

### 트레이드오프
- 정책 수정 대신 이력 누적 방식 장점: 감사와 설명이 쉽다.
- 단점: 데이터가 계속 쌓이고, "현재 정책" 조회 규칙을 명확히 유지해야 한다.

### 구현 반영 메모
- `RatePolicy` 엔티티와 `RatePolicyRepository` 를 추가했다.
- 관리자 정책 등록 `POST /api/admin/policies` 를 구현했다.
- 관리자 정책 목록 조회 `GET /api/admin/policies` 를 구현했다.
- 정책은 덮어쓰기 대신 이력 누적 방식으로 저장하는 구조를 유지했다.

---

## 4.5 4단계: Billing

### 상태
- 완료

### 목표
- 사용량 + 정책으로 청구 생성
- 중복 청구 방지
- 상태 관리

### 생성 대상 파일
- `src/main/java/com/publicutility/manager/billing/domain/Billing.java`
- `src/main/java/com/publicutility/manager/billing/domain/BillingStatus.java`
- `src/main/java/com/publicutility/manager/billing/repository/BillingRepository.java`
- `src/main/java/com/publicutility/manager/billing/dto/BillingResponse.java`
- `src/main/java/com/publicutility/manager/billing/service/BillingService.java`
- `src/main/java/com/publicutility/manager/billing/service/BillingCalculator.java`
- `src/main/java/com/publicutility/manager/billing/controller/UserBillingController.java`
- `src/main/java/com/publicutility/manager/billing/controller/AdminBillingController.java`

### 접근 방식
- 초기 버전은 서비스 메서드에서 수동 청구 생성이 가능해야 한다.
- 배치 전에 계산 로직을 독립 클래스로 분리해 테스트 가능하게 만든다.
- `billing` 은 계산 결과물이므로 원본 `usage_history` 와 분리한다.
- 금액 계산 시 소수점 처리와 절사 정책을 명확히 정한다.
- 초기 정책은 "원 단위 절사" 또는 "소수점 둘째 자리까지 반올림" 중 하나를 문서로 고정하고 시작한다.

### 코드 스니펫
```java
@Component
public class BillingCalculator {

    public BigDecimal calculate(BigDecimal usageAmount, RatePolicy policy) {
        BigDecimal rawAmount = policy.getBaseRate()
            .add(usageAmount.multiply(policy.getUnitRate()));

        return rawAmount.setScale(0, RoundingMode.DOWN);
    }
} 
```

```java
@Entity
@Table(
    name = "billing",
    uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "year_month"})
)
public class Billing extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long billingId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "policy_id")
    private RatePolicy policy;

    @Column(name = "year_month", nullable = false, length = 7)
    private String yearMonth;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BillingStatus status;
}
```

```java
@Transactional
public Long createBilling(Long userId, String yearMonth) {
    if (billingRepository.existsByUser_UserIdAndYearMonth(userId, yearMonth)) {
        throw new BillingAlreadyExistsException();
    }

    UsageHistory usage = usageHistoryRepository.findByUserAndMonth(userId, yearMonth)
        .orElseThrow(UsageNotFoundException::new);

    RatePolicy policy = ratePolicyRepository
        .findFirstByActiveTrueAndEffectiveDateLessThanEqualOrderByEffectiveDateDesc(toFirstDay(yearMonth))
        .orElseThrow(InvalidPolicyException::new);

    BigDecimal totalAmount = billingCalculator.calculate(usage.getUsageAmount(), policy);

    Billing billing = Billing.create(usage.getUser(), policy, yearMonth, totalAmount);
    return billingRepository.save(billing).getBillingId();
}
```

### 트레이드오프
- 계산 클래스를 분리하면 테스트가 쉬워진다.
- 대신 클래스 수가 늘어나 초반에는 구조가 조금 복잡해 보일 수 있다.
- 절사/반올림 정책을 일찍 고정하면 계산 일관성이 높아진다.
- 반대로 정책을 늦게 정하면 청구 금액 불일치와 테스트 수정 비용이 커질 수 있다.

### 구현 반영 메모
- `Billing`, `BillingStatus`, `BillingRepository` 를 추가했다.
- 원 단위 절사 규칙을 가진 `BillingCalculator` 를 추가했다.
- 관리자 수동 청구 생성 `POST /api/admin/billings/manual` 을 구현했다.
- 사용자 본인 청구 조회 `GET /api/user/billings` 와 관리자 전체 청구 조회 `GET /api/admin/billings` 를 구현했다.
- 중복 청구는 서비스 검증과 DB 유니크 제약으로 함께 방어했다.

---

## 4.6 5단계: Payment

### 상태
- 완료

### 목표
- 납부 기록 저장
- 납부 완료 시 청구 상태 갱신

### 생성 대상 파일
- `src/main/java/com/publicutility/manager/payment/domain/Payment.java`
- `src/main/java/com/publicutility/manager/payment/domain/PaymentStatus.java`
- `src/main/java/com/publicutility/manager/payment/repository/PaymentRepository.java`
- `src/main/java/com/publicutility/manager/payment/dto/PaymentCreateRequest.java`
- `src/main/java/com/publicutility/manager/payment/dto/PaymentResponse.java`
- `src/main/java/com/publicutility/manager/payment/service/PaymentService.java`
- `src/main/java/com/publicutility/manager/payment/controller/UserPaymentController.java`
- `src/main/java/com/publicutility/manager/payment/controller/AdminPaymentController.java`

### 접근 방식
- 초반에는 `Billing 1 : 1 Payment` 로 단순하게 시작한다.
- 부분 납부가 필요해지면 `1 : N` 으로 확장한다.
- 납부 저장과 청구 상태 변경은 한 트랜잭션으로 처리한다.

### 코드 스니펫
```java
@Transactional
public Long pay(Long billingId, PaymentCreateRequest request) {
    Billing billing = billingRepository.findById(billingId)
        .orElseThrow(BillingNotFoundException::new);

    if (billing.isPaid()) {
        throw new AlreadyPaidBillingException();
    }

    Payment payment = Payment.create(
        billing,
        request.paidAmount(),
        request.paymentMethod()
    );

    billing.markPaid();

    paymentRepository.save(payment);
    return payment.getPaymentId();
}
```

### 트레이드오프
- 1:1 결제 장점: 구현이 단순하다.
- 1:1 결제 단점: 부분 납부, 분할 납부 같은 요구사항 확장이 어렵다.
- 1:N 결제 장점: 실무 확장성이 높다.
- 1:N 결제 단점: 상태 계산과 합계 검증이 복잡해진다.

### 구현 반영 메모
- `Payment`, `PaymentStatus`, `PaymentRepository` 를 추가했다.
- 사용자 납부 `POST /api/user/payments` 와 본인 납부 조회 `GET /api/user/payments` 를 구현했다.
- 관리자 전체 납부 조회 `GET /api/admin/payments` 와 관리자 납부 등록 `POST /api/admin/payments` 도 구현했다.
- 납부 저장과 동시에 `Billing` 상태를 `PAID` 로 변경하도록 반영했다.
- 사용자 본인 청구가 아닌 경우 납부하지 못하도록 소유권 검증을 추가했다.

---

## 4.7 6단계: Admin

### 상태
- 완료

### 목표
- 관리자 목록 조회
- 사용자 상태 변경
- 전체 청구 조회
- 정책 관리와 수동 정산 실행

### 생성 대상 파일
- `src/main/java/com/publicutility/manager/user/controller/AdminUserController.java`
- `src/main/java/com/publicutility/manager/user/dto/UserSummaryResponse.java`
- `src/main/java/com/publicutility/manager/admin/service/AdminService.java`

### 접근 방식
- 관리자 API 는 조회량이 많아질 수 있으므로 페이징을 기본으로 둔다.
- 사용자 상태 변경은 서비스 메서드에 명시적인 행위 메서드로 구현한다.

### 코드 스니펫
```java
@GetMapping("/api/admin/users")
public ApiResponse<Page<UserSummaryResponse>> getUsers(Pageable pageable) {
    return ApiResponse.ok(adminService.getUsers(pageable));
}
```

### 트레이드오프
- 관리자 기능을 각 도메인에 나누면 책임이 분산되어 관리가 편하다.
- 반대로 `AdminService` 하나에 몰면 초반에는 빠르지만 나중에 비대해질 수 있다.

### 구현 반영 메모
- `AdminService` 를 추가해 관리자 사용자 관리 기능을 모았다.
- 관리자 사용자 목록 조회 `GET /api/admin/users` 를 페이징 형태로 구현했다.
- 관리자 사용자 상태 변경 `PATCH /api/admin/users/{userId}/status` 를 구현했다.
- 정책 관리, 전체 청구 조회, 수동 청구 실행, 관리자 납부 조회/등록은 앞 단계에서 추가된 관리자 API와 함께 동작한다.

---

## 4.8 7단계: Batch

### 상태
- 완료
### 목표
- 대상 월 사용량 조회
- 정책 조회
- 청구 생성
- 중복 청구 방지

### 생성 대상 파일
- `src/main/java/com/publicutility/manager/batch/common/BatchConfig.java`
- `src/main/java/com/publicutility/manager/batch/billing/BillingJobConfig.java`
- `src/main/java/com/publicutility/manager/batch/billing/UsageBillingReader.java`
- `src/main/java/com/publicutility/manager/batch/billing/BillingItemProcessor.java`
- `src/main/java/com/publicutility/manager/batch/billing/BillingItemWriter.java`

### 접근 방식
- 먼저 서비스 레이어에서 청구 생성 로직을 안정화한 뒤, 배치는 그 로직을 재사용한다.
- JobParameter 로 처리 대상 `yearMonth` 를 받는다.
- DB 유니크 제약과 사전 존재 체크를 함께 사용해 멱등성을 높인다.
- 패키지 구조는 `reader/processor/writer` 공통 폴더보다 `billing` 잡 단위로 묶는다.
- 이후 `overdue-notice`, `statistics` 같은 배치가 추가돼도 잡별 응집도를 유지할 수 있게 설계한다.

### 코드 스니펫
```java
@Bean
public Job billingJob(JobRepository jobRepository, Step billingStep) {
    return new JobBuilder("billingJob", jobRepository)
        .start(billingStep)
        .build();
}
```

```java
@Bean
public Step billingStep(
    JobRepository jobRepository,
    PlatformTransactionManager transactionManager,
    ItemReader<UsageHistory> reader,
    ItemProcessor<UsageHistory, Billing> processor,
    ItemWriter<Billing> writer
) {
    return new StepBuilder("billingStep", jobRepository)
        .<UsageHistory, Billing>chunk(100, transactionManager)
        .reader(reader)
        .processor(processor)
        .writer(writer)
        .build();
}
```

### 트레이드오프
- Spring Batch 장점: 대량 처리, 재실행, 단계 관리가 강하다.
- 단점: 일반 CRUD 프로젝트에 비해 초기 학습 비용이 높다.
- 수동 서비스 방식 장점: 디버깅이 쉽다.
- 단점: 월말 대량 정산 자동화에는 한계가 있다.
- 잡 단위 패키징 장점: 배치 종류가 늘어나도 파일이 섞이지 않는다.
- 잡 단위 패키징 단점: 초기에 배치가 하나뿐일 때는 구조가 조금 과해 보일 수 있다.

### 구현 반영 메모
- `spring-boot-starter-batch` 의존성을 추가했다.
- `billingJob` 과 `billingStep` 기반 배치 Job 을 추가했다.
- `UsageBillingReader`, `BillingItemProcessor`, `BillingItemWriter` 로 월별 사용량을 읽고 청구를 생성하도록 구현했다.
- 관리자 배치 실행 API `POST /api/admin/batch/billings` 를 추가했다.
- 배치 재실행 시 이미 청구된 건은 건너뛰도록 처리해 중복 청구를 방지했다.
- 테스트 환경에서는 `spring.batch.jdbc.initialize-schema=always` 로 메타 테이블을 자동 생성한다.

---

## 4.9 테스트 원칙

### 목표
- 각 단계 완료 직후 테스트 수행
- 계산 로직 테스트
- 권한 테스트
- 통합 테스트
- Swagger/OpenAPI 문서화

### 생성 대상 파일
- `src/test/java/com/publicutility/manager/auth/AuthIntegrationTest.java`
- `src/test/java/com/publicutility/manager/usage/UsageIntegrationTest.java`
- `src/test/java/com/publicutility/manager/policy/RatePolicyIntegrationTest.java`
- `src/test/java/com/publicutility/manager/billing/BillingIntegrationTest.java`
- `src/test/java/com/publicutility/manager/payment/PaymentIntegrationTest.java`
- `src/test/java/com/publicutility/manager/admin/AdminIntegrationTest.java`
- `src/test/java/com/publicutility/manager/batch/BillingBatchTest.java`

### 접근 방식
- 테스트는 마지막에 한 번 몰아서 하지 않고, 각 단계가 끝날 때마다 바로 수행한다.
- `User/Auth` 단계가 끝나면 회원가입, 로그인, 권한 관련 테스트를 수행한다.
- `UsageHistory`, `RatePolicy`, `Billing`, `Payment` 단계가 끝날 때마다 해당 서비스와 API 테스트를 추가한다.
- 배치 단계가 끝나면 중복 청구 방지와 재실행 테스트를 수행한다.
- 통합 테스트는 "회원가입 -> 로그인 -> 조회" 와 "사용량 등록 -> 청구 생성" 흐름을 검증한다.
- 관리자 권한 접근 실패도 반드시 테스트한다.
- 현재 코드베이스는 단위 테스트보다 통합 테스트 중심으로 검증하고 있다.
- `BillingCalculatorTest`, `BillingServiceTest` 같은 세분화 단위 테스트는 아직 미구현이다.

### 코드 스니펫
```java
@Test
void calculate_shouldReturnBasePlusUsageTimesUnitRate() {
    RatePolicy policy = new RatePolicy("basic", new BigDecimal("1000"), new BigDecimal("50"), LocalDate.now(), true);

    BigDecimal result = billingCalculator.calculate(new BigDecimal("20"), policy);

    assertThat(result).isEqualByComparingTo("2000");
}
```

### 트레이드오프
- 테스트를 초반부터 쓰면 속도는 조금 느려지지만, 후반 장애를 크게 줄인다.
- 테스트를 뒤로 미루면 당장은 빠르지만 정산 로직에서 버그 위험이 커진다.

### 1단계 테스트 반영 내역
- `src/test/java/com/publicutility/manager/auth/AuthIntegrationTest.java` 를 추가했다.
- 검증한 흐름:
  - 회원가입 성공
  - 로그인 성공
  - 로그인 세션으로 `/api/user/me` 조회 성공
  - 중복 `loginId` 가입 실패
  - 비인증 상태 `/api/user/me` 접근 실패
- 실행 결과: `./gradlew test` 통과

### 2단계 테스트 반영 내역
- `src/test/java/com/publicutility/manager/usage/UsageIntegrationTest.java` 를 추가했다.
- 검증한 흐름:
  - 관리자 사용량 등록 성공
  - 사용자 본인 사용량 조회 성공
  - 같은 사용자 같은 월 중복 등록 실패
  - 일반 사용자 관리자 API 접근 실패
- 실행 결과: `./gradlew test` 통과

### 3단계 테스트 반영 내역
- `src/test/java/com/publicutility/manager/policy/RatePolicyIntegrationTest.java` 를 추가했다.
- 검증한 흐름:
  - 관리자 정책 등록 성공
  - 관리자 정책 목록 조회 성공
  - 일반 사용자 관리자 정책 API 접근 실패
- 실행 결과: `./gradlew test` 통과

### 4단계 테스트 반영 내역
- `src/test/java/com/publicutility/manager/billing/BillingIntegrationTest.java` 를 추가했다.
- 검증한 흐름:
  - 관리자 수동 청구 생성 성공
  - 사용자 본인 청구 조회 성공
  - 같은 사용자 같은 월 중복 청구 실패
  - 해당 월 기준 최신 활성 정책 적용 성공
- 실행 결과: `./gradlew test` 통과

### 5단계 테스트 반영 내역
- `src/test/java/com/publicutility/manager/payment/PaymentIntegrationTest.java` 를 추가했다.
- 검증한 흐름:
  - 사용자 본인 청구 납부 성공
  - 본인 납부 내역 조회 성공
  - 납부 후 청구 상태 `PAID` 반영 성공
  - 중복 납부 실패
  - 다른 사용자 청구 납부 시도 실패
- 실행 결과: `./gradlew test` 통과

### 6단계 테스트 반영 내역
- `src/test/java/com/publicutility/manager/admin/AdminIntegrationTest.java` 를 추가했다.
- 검증한 흐름:
  - 관리자 사용자 목록 조회 성공
  - 관리자 사용자 상태 변경 성공
  - 일반 사용자 관리자 사용자 API 접근 실패
- 실행 결과: `./gradlew test` 통과

### 7단계 테스트 반영 내역
- `src/test/java/com/publicutility/manager/batch/BillingBatchTest.java` 를 추가했다.
- 검증한 흐름:
  - 관리자 배치 청구 실행 성공
  - 배치 실행 후 청구 데이터 생성 성공
  - 같은 월 배치 재실행 시 중복 청구 미생성
- 실행 결과: `./gradlew test` 통과

### Swagger/OpenAPI 반영 내역
- `springdoc-openapi-starter-webmvc-ui` 의존성을 추가했다.
- `OpenApiConfig` 로 기본 문서 메타데이터를 구성했다.
- `/swagger-ui/**`, `/v3/api-docs/**` 는 비인증 접근 가능하도록 보안 규칙을 추가했다.
- `SwaggerIntegrationTest` 로 문서 엔드포인트 접근을 검증했다.
- 실행 결과: `./gradlew test` 통과

---

## 4. 추천 API 우선순위

초기 MVP 는 아래 API 부터 만드는 것이 좋다.

### 1차
- `POST /api/auth/signup`
- `POST /api/auth/login`
- `GET /api/user/me`

### 2차
- `POST /api/admin/usages`
- `GET /api/user/usages`
- `POST /api/admin/policies`
- `GET /api/admin/policies`

### 3차
- `POST /api/admin/billings/manual`
- `GET /api/user/billings`
- `POST /api/user/payments`
- `GET /api/user/payments`

### 4차
- `POST /api/admin/batch/billings`
- `GET /api/admin/billings`
- `GET /api/admin/users`

---

## 5. DB 설계 구현 메모

### 필수 제약조건
- `users.login_id` unique
- `usage_history(user_id, year_month)` unique
- `billing(user_id, year_month)` unique

현재 상태 메모:
- 위 3개 제약은 엔티티 매핑 기준으로 반영되어 있다.
- `payment(billing_id)` 는 현재 서비스 로직으로 1건 납부를 보장하고 있으며, DB 유니크 제약은 아직 추가하지 않았다.
- 운영 DB 제약과 인덱스를 더 엄격히 관리하려면 추후 Flyway/Liquibase 도입을 검토할 수 있다.

### 추천 인덱스
- `users(login_id)`
- `usage_history(user_id, year_month)`
- `billing(user_id, year_month)`
- `rate_policy(effective_date)`
- `payment(billing_id)`

### 접근 방식
- 애플리케이션 검증만 믿지 말고 DB 제약조건도 반드시 같이 둔다.
- 정산 시스템은 서비스 레벨 체크만으로는 중복을 완전히 막기 어렵다.

---

## 6. 예외 처리 계획

### 추천 예외 클래스
- `UserNotFoundException`
- `DuplicateLoginIdException`
- `DuplicateUsageException`
- `UsageNotFoundException`
- `InvalidPolicyException`
- `BillingAlreadyExistsException`
- `BillingNotFoundException`
- `AlreadyPaidBillingException`
- `UnauthorizedAccessException`

### 접근 방식
- 도메인별 예외를 따로 두되, 공통 부모 예외를 하나 둔다.
- 에러 응답은 코드, 메시지, 경로, 시간 정보를 포함한다.

---

## 7. 보안 구현 메모

### 초기
- 현재는 전체 `permitAll` 개발용 설정

### 다음 단계
- 인증 적용
- 세션 로그인 적용
- 권한별 접근 제어 적용

현재 상태 메모:
- 이 항목은 이미 반영 완료 상태다.
- 현재 보안 규칙은 `/api/auth/**` 공개, `/api/user/**` 인증 필요, `/api/admin/**` 관리자 전용이다.
- 인증 방식은 세션 기반이며, JWT 전환은 별도 확장 작업이 필요하다.

### 추가 고려
- `@AuthenticationPrincipal` 로 로그인 사용자 주입
- 비밀번호 변경 시 기존 비밀번호 검증
- 사용자 상태가 `LOCKED` 이면 로그인 차단

---

## 8. 운영 보완 메모

### 현재 확인된 항목
- 기본 실행 포트는 `8080` 이다.
- 로컬 개발 중 포트 충돌이 날 수 있으므로 실행 전 포트 점유 확인이 필요하다.
- 기본 설정에서는 `spring.jpa.open-in-view` 경고가 보일 수 있다.

### 다음 보완 후보
- `spring.jpa.open-in-view=false` 검토
- Flyway/Liquibase 도입
- Next.js 프론트엔드 추가
- 단위 테스트 세분화
- E2E 테스트 도입

---

## 9. 구현 시 주의사항

### 1. 청구는 원본 데이터를 덮어쓰지 않는다
- `UsageHistory` 는 원본
- `Billing` 은 계산 결과

### 2. 정책은 수정 이력 개념으로 관리한다
- 기존 정책을 직접 바꾸기보다 새 정책을 등록한다

### 3. 상태값은 enum 으로 강제한다
- 문자열 하드코딩을 최소화한다

### 4. 트랜잭션 경계를 명확히 둔다
- 사용량 등록
- 청구 생성
- 납부 처리

### 5. 배치는 멱등성을 우선한다
- 같은 월을 다시 돌려도 중복 청구가 생기지 않아야 한다

---

## 10. 최종 추천 구현 순서

1. User/Auth
2. UsageHistory
3. RatePolicy
4. Billing
5. Payment
6. Admin
7. Batch

공통 기반 세팅은 본격 구현 전에 선행 작업으로 먼저 처리한다.
테스트는 별도 마지막 단계가 아니라, 각 단계가 끝날 때마다 바로 수행한다.

현재 진행 상태:
- 완료: User/Auth
- 완료: User/Auth 단계 Security 구성
- 완료: UsageHistory
- 완료: RatePolicy
- 완료: Billing
- 완료: Payment
- 완료: Admin
- 완료: Batch
- 완료: User/Auth 단계 테스트
- 완료: UsageHistory 단계 테스트
- 완료: RatePolicy 단계 테스트
- 완료: Billing 단계 테스트
- 완료: Payment 단계 테스트
- 완료: Admin 단계 테스트
- 완료: Batch 단계 테스트
- 완료: Swagger/OpenAPI
- 미완료: `BillingCalculatorTest`, `BillingServiceTest` 같은 세분화 단위 테스트
- 다음 단계: 테스트 세분화 또는 운영 정리

이 순서를 추천하는 이유는 의존성이 가장 자연스럽기 때문이다.

- `User/Auth` 가 먼저 있어야 로그인 사용자와 권한 기준이 생긴다.
- `UsageHistory`, `RatePolicy` 가 있어야 `Billing` 계산이 가능하다.
- `Billing` 이 있어야 `Payment` 가 성립한다.
- `Admin` 은 앞 단계 도메인들을 관리하는 기능이므로 뒤에 붙이는 편이 깔끔하다.
- 수동 청구 로직 없이 `Batch` 를 먼저 만들면 디버깅이 어렵다.
- 테스트를 각 단계 직후 수행해야 어느 변경에서 문제가 생겼는지 빠르게 찾을 수 있다.

---

## 11. 한 줄 결론

이 프로젝트는 "CRUD 여러 개"로 보면 안 되고, 아래 흐름을 완성하는 프로젝트로 봐야 한다.

`사용자 인증 -> 사용량 등록 -> 정책 적용 -> 청구 생성 -> 납부 처리 -> 월말 배치 자동화`

따라서 구현도 이 흐름의 선후관계를 따라가야 가장 안정적으로 완성할 수 있다.

---

## 12. Next.js 프론트엔드 계획

### 목표
- Swagger 없이 실제 웹 화면으로 시스템을 사용할 수 있게 한다.
- 일반 사용자와 관리자 각각의 페이지를 제공한다.
- 현재 Spring Boot API 서버를 그대로 활용한다.

### 추천 구현 순서
1. `frontend` 디렉터리에 Next.js App Router 프로젝트 생성
2. 공통 레이아웃과 API 클라이언트 작성
3. 로그인 / 회원가입 화면 구현
4. 사용자 페이지 구현
5. 관리자 페이지 구현
6. 세션 쿠키 기반 연동 안정화
7. 필요 시 E2E 테스트 추가

### 추천 초기 페이지
- `/login`
- `/signup`
- `/me`
- `/usages`
- `/billings`
- `/payments`
- `/admin`
- `/admin/users`
- `/admin/policies`
- `/admin/usages`
- `/admin/batch`

### 추천 파일 구조
```text
frontend
 ┣ src
 ┃ ┣ app
 ┃ ┃ ┣ login
 ┃ ┃ ┣ signup
 ┃ ┃ ┣ me
 ┃ ┃ ┣ usages
 ┃ ┃ ┣ billings
 ┃ ┃ ┣ payments
 ┃ ┃ ┗ admin
 ┃ ┣ components
 ┃ ┣ features
 ┃ ┣ lib
 ┃ ┗ styles
 ┣ public
 ┣ package.json
 ┗ next.config.ts
```

### 핵심 구현 메모
- 프론트는 별도 앱으로 두고, 백엔드는 API 서버로 유지한다.
- 현재 인증 방식은 세션 기반이므로, 프론트 요청은 `credentials: 'include'` 전제를 둔다.
- 로컬 개발 시 보통 `Next.js 3000`, `Spring Boot 8080` 조합이 되므로 CORS 대응이 필요하다.
- 관리자 화면에서 메뉴를 숨기는 것과 실제 권한 보장은 별개이며, 최종 권한 검증은 백엔드가 담당한다.

### 트레이드오프
- 장점: 실제 서비스처럼 보이는 UI를 빠르게 만들 수 있다.
- 장점: App Router 기준으로 페이지 구조를 명확하게 잡을 수 있다.
- 단점: CORS, 쿠키, 세션 유지 개념이 추가된다.
- 단점: 프론트와 백엔드가 분리되면서 실행 절차가 조금 복잡해진다.

### 현재 상태
- 백엔드 MVP: 완료
- Swagger/OpenAPI: 완료
- Next.js 프론트엔드: 미구현
- 다음 실제 작업: `frontend` 앱 설계 승인 후 생성

---

## 13. 다음에 이어할 작업 메모

이 섹션은 다음 작업 때 바로 이어서 보기 위한 핸드오프 메모다.

### 지금까지 완료한 핵심 백엔드 범위
- `User/Auth` 구현 및 세션 기반 로그인/로그아웃 반영 완료
- `UsageHistory` 관리자 조회/수정 반영 완료
- `RatePolicy` 현재 적용 정책 조회, 활성 상태 변경, 중복 활성 정책 방지 반영 완료
- `Billing` 수동 청구 생성 및 관리자 조건 검색 반영 완료
- `Payment` 금액 일치 검증, 관리자 조건 검색 반영 완료
- `Admin` 사용자 목록 조회/상태 변경 반영 완료
- `Batch` 월별 청구 실행 반영 완료
- `GET /api/admin/billings`, `GET /api/admin/payments` 는 필터 + 페이징 응답까지 반영 완료

### 지금 코드 기준 운영 규칙
- 인증은 세션 기반이다
- 납부는 `청구 1건당 1회 완납` 모델이다
- `paidAmount == billing.totalAmount` 검증이 들어가 있다
- 부분 납부, 환불, 납부 취소는 아직 지원하지 않는다
- 청구 취소/재계산은 아직 없다

### 다음 1순위 후보
1. `GET /api/admin/usages` 페이징 필요 여부 검토
2. `GET /api/admin/policies` 페이징 필요 여부 검토
3. 백엔드 작업을 잠시 멈추고 `frontend` 설계 문서 작성

### 백엔드를 계속할 경우 추천 순서
1. `GET /api/admin/usages` 에 페이징을 붙일지 먼저 결정
2. 필요하면 `GET /api/admin/policies` 도 같은 방식으로 정리
3. 그다음에만 청구 취소/재계산 같은 큰 주제를 별도 phase 로 검토

### 프론트로 넘어갈 경우 시작점
- `frontend` 디렉터리 설계 문서 먼저 작성
- 로그인 / 회원가입 / 관리자 목록 화면 우선순위 정리
- 세션 쿠키 기반 연동 규칙을 문서에 먼저 적기

### 다음 작업 시작 전에 다시 볼 파일
- `research.md`
- `plan.md`
- `src/main/java/com/publicutility/manager/billing/controller/AdminBillingController.java`
- `src/main/java/com/publicutility/manager/payment/controller/AdminPaymentController.java`
- `src/main/java/com/publicutility/manager/SecurityConfig.java`

### 이번 턴 문서 반영 메모
- 실제 코드 기준으로 `frontend` 디렉터리는 아직 없음 확인
- `SecurityConfig` 기준 세션 인증, `csrf` 비활성화, CORS 미설정 상태 확인
- 전체 테스트 `./gradlew test` 통과 확인
- 다음 승인 대기 문서로 `frontend-plan.md` 추가
- 승인 후 1차 구현으로 `frontend` Next.js 앱과 로그인/회원가입/내 정보/관리자 사용자 목록 페이지 반영
- 이어서 사용자 조회 3종과 관리자 조회 4종 페이지 반영
- 이어서 공통 세션 바, 세션 만료 리다이렉트, 관리자 권한 공통 가드 반영
- 이어서 관리자 사용량/정책/청구/납부 입력 폼 반영
- 이어서 관리자 배치 실행 화면 반영
- 이어서 관리자 공통 보호/메시지/페이지네이션 컴포넌트로 프론트 구조 정리
- 이어서 프론트 입력값 검증과 공통 폼 섹션 컴포넌트 반영
- 새 디자인 작업용 승인 대기 문서로 `frontend-redesign-plan.md` 추가
- 승인 후 홈/레이아웃/세션 바 리디자인 1차 반영
- 홈 히어로 밀도 축소와 메인 헤드라인 크기 미세 조정 반영
- 로그인 성공 후 기본 이동 경로를 `/` 로 조정
- 좌측 상단 `PubManager` 브랜드 클릭 시 홈 이동 반영
- 상단 네비게이션을 역할 기준으로 단순화
- 비로그인 상태에서는 역할 배너를 숨기고 세션 블록에만 로그인/회원가입 버튼 표시
- `USER` 로그인 시 `User` 배너만, `ADMIN` 로그인 시 `Admin` 배너만 표시하도록 정리
- 역할별 배너 안에 `내 정보` 링크를 함께 배치해 상단 구조 정리
- 로컬 확인용 관리자 계정 `admin / password` 준비
