
# research.md
## 공공 사용량·요금 관리 시스템 연구 문서
### Public Utility Usage & Billing Management System Research

---

# 0. 문서 목적

이 문서는 **공공 사용량·요금 관리 시스템 프로젝트**를 매우 상세하게 분석하고 설계한 연구 문서이다.  
단순한 기능 목록이 아니라, 다음 내용을 모두 포함한다.

- 왜 이 프로젝트를 선택하는지
- 어떤 실무 문제를 해결하는지
- 전체 시스템이 어떻게 작동하는지
- 각 기술을 왜 사용하는지
- DB 구조를 왜 그렇게 설계하는지
- 인증/인가가 어떻게 흐르는지
- 요금 계산 로직과 정산 배치가 어떻게 동작하는지
- 예외 처리, 트랜잭션, 보안, 성능, 확장성은 어떻게 고려하는지
- 면접에서 어떻게 설명하면 좋은지

즉, 이 문서는 단순 README가 아니라 **프로젝트의 설계 철학, 구조, 데이터 흐름, 기술적 의사결정, 운영 관점까지 모두 정리한 리서치 문서**다.

현재 코드베이스 반영 메모:
- 핵심 기능인 `User/Auth`, `UsageHistory`, `RatePolicy`, `Billing`, `Payment`, `Admin`, `Batch` 는 이미 구현되어 있다.
- `Swagger/OpenAPI` 도 구현되어 있다.
- 따라서 이 문서는 "이상적인 설계 방향"과 "현재 구현 상태"를 함께 설명하는 기준 문서로 본다.
- 아직 미구현인 대표 항목은 일부 세분화 단위 테스트다.

## 0.1 현재 기준 우선 확인: User/Auth 실제 상태

이번 작업 시작점은 `User/Auth` 이므로, 아래 내용은 실제 코드 기준으로 먼저 확인한 요약이다.

### 관련 파일 경로
- `src/main/java/com/publicutility/manager/SecurityConfig.java`
- `src/main/java/com/publicutility/manager/auth/controller/AuthController.java`
- `src/main/java/com/publicutility/manager/auth/service/AuthService.java`
- `src/main/java/com/publicutility/manager/auth/security/CustomUserDetailsService.java`
- `src/main/java/com/publicutility/manager/auth/security/LoginUser.java`
- `src/main/java/com/publicutility/manager/auth/dto/SignUpRequest.java`
- `src/main/java/com/publicutility/manager/auth/dto/LoginRequest.java`
- `src/main/java/com/publicutility/manager/auth/dto/AuthResponse.java`
- `src/main/java/com/publicutility/manager/user/domain/User.java`
- `src/main/java/com/publicutility/manager/user/domain/UserRole.java`
- `src/main/java/com/publicutility/manager/user/domain/UserStatus.java`
- `src/main/java/com/publicutility/manager/user/controller/UserController.java`
- `src/main/java/com/publicutility/manager/user/controller/AdminUserController.java`
- `src/main/java/com/publicutility/manager/admin/service/AdminService.java`
- `src/main/java/com/publicutility/manager/user/repository/UserRepository.java`
- `src/main/java/com/publicutility/manager/common/exception/GlobalExceptionHandler.java`
- `src/main/resources/application.yaml`
- `src/main/resources/application-test.yaml`
- `src/test/java/com/publicutility/manager/auth/AuthIntegrationTest.java`
- `src/test/java/com/publicutility/manager/admin/AdminIntegrationTest.java`

### 현재 구조 요약
- 인증 방식은 JWT가 아니라 세션 기반이다.
- 로그인 성공 시 `AuthController` 가 `SecurityContext` 를 직접 만들고 세션 저장소에 넣는다.
- 비밀번호는 `BCryptPasswordEncoder` 로 암호화한다.
- 권한은 `USER`, `ADMIN` 두 가지다.
- 사용자 상태는 `ACTIVE`, `INACTIVE`, `LOCKED` 세 가지다.
- `ACTIVE` 만 정상 로그인 가능하다.
- `LOCKED` 는 잠금 처리되어 로그인할 수 없다.
- `INACTIVE` 는 `LoginUser.isEnabled()` 가 `false` 이므로 비활성 계정으로 처리된다.

### 현재 API 동작
- `POST /api/auth/signup`
  - 누구나 호출 가능
  - 기본 권한은 `USER`
  - 기본 상태는 `ACTIVE`
- `POST /api/auth/login`
  - 누구나 호출 가능
  - 로그인 성공 시 세션 생성
- `POST /api/auth/logout`
  - 누구나 호출 가능
  - 세션이 있으면 무효화
  - 서버 `SecurityContext` 도 함께 비운다
- `GET /api/user/me`
  - 로그인 필요
  - 세션에 저장된 사용자 정보로 응답
- `GET /api/admin/users`
  - `ADMIN` 만 가능
- `PATCH /api/admin/users/{userId}/status`
  - `ADMIN` 만 가능

### 보안 흐름 요약
1. 사용자가 `loginId`, `password` 로 로그인 요청
2. `AuthService.authenticate()` 가 `AuthenticationManager` 호출
3. `CustomUserDetailsService` 가 `UserRepository.findByLoginId()` 로 사용자 조회
4. Spring Security 가 비밀번호와 계정 상태를 검사
5. 성공 시 `AuthController` 가 `SecurityContextRepository` 에 저장
6. 이후 요청은 세션 기반으로 인증 사용자 복원

### DB 흐름 요약
- 운영 프로필은 PostgreSQL 을 사용한다.
- `spring.jpa.hibernate.ddl-auto=update` 이므로 실행 시 테이블 구조가 자동 반영될 수 있다.
- 테스트 프로필은 H2 메모리 DB 를 사용한다.
- 테스트에서는 `ddl-auto=create-drop` 이다.

### 제약사항과 리스크
- 공개 회원가입으로는 `ADMIN` 계정을 만들 수 없다.
- 대신 `APP_ADMIN_LOGIN_ID`, `APP_ADMIN_PASSWORD`, `APP_ADMIN_NAME` 환경 변수가 모두 주어지면 초기 관리자 계정을 자동 생성한다.
- 세션 기반이므로 프론트 연동 시 쿠키 포함 요청이 필요하다.
- `User/Auth` 는 통합 테스트가 있지만, `CustomUserDetailsService`, 상태별 로그인 실패 같은 세분화 테스트는 아직 없다.
- 운영 DB 설정이 `update` 이므로, 구조 변경 시 의도치 않은 스키마 변경 리스크가 있다.

### 최근 반영 사항
- `POST /api/auth/logout` 이 추가되었다.
- `INACTIVE` 로그인 실패는 `AUTH_004` 로 응답한다.
- `LOCKED` 로그인 실패는 `AUTH_005` 로 응답한다.
- 초기 관리자 계정 자동 생성은 설정값이 모두 있을 때만 동작하고, 같은 `loginId` 가 이미 있으면 다시 만들지 않는다.

### 다음 단계 판단 메모
- 현재 `User/Auth` 는 "처음 동작시키기" 기준으로는 이미 구현되어 있다.
- 다음에 손볼 후보는 두 갈래다.
- 후보 1: 인증 보강
  - 로그아웃
  - 상태별 로그인 실패 테스트 보강
  - 초기 관리자 계정 준비 방식 정리
- 후보 2: 다음 도메인 확장
  - 이미 구현된 `UsageHistory`, `RatePolicy`, `Billing` 흐름을 문서 기준으로 다시 정리하고 필요한 개선점만 골라 진행

## 0.2 현재 기준 우선 확인: UsageHistory 실제 상태

`UsageHistory` 는 이후 `Billing`, `Batch` 의 입력 데이터이므로, 단순 CRUD처럼 보여도 영향 범위가 크다.

### 관련 파일 경로
- `src/main/java/com/publicutility/manager/usage/domain/UsageHistory.java`
- `src/main/java/com/publicutility/manager/usage/dto/UsageCreateRequest.java`
- `src/main/java/com/publicutility/manager/usage/dto/UsageResponse.java`
- `src/main/java/com/publicutility/manager/usage/repository/UsageHistoryRepository.java`
- `src/main/java/com/publicutility/manager/usage/service/UsageService.java`
- `src/main/java/com/publicutility/manager/usage/controller/AdminUsageController.java`
- `src/main/java/com/publicutility/manager/usage/controller/UserUsageController.java`
- `src/test/java/com/publicutility/manager/usage/UsageIntegrationTest.java`
- `src/main/java/com/publicutility/manager/billing/service/BillingService.java`
- `src/main/java/com/publicutility/manager/batch/billing/UsageBillingReader.java`
- `src/main/java/com/publicutility/manager/batch/billing/BillingItemProcessor.java`

### 현재 구조 요약
- 테이블명은 `usage_history` 이다.
- 한 사용자당 같은 `yearMonth` 는 1건만 저장할 수 있다.
- 이 제약은 서비스 중복 검사와 DB 유니크 제약 둘 다로 막고 있다.
- `yearMonth` 는 `String` 으로 저장하고 형식은 `yyyy-MM` 검증을 사용한다.
- `usageAmount` 는 `BigDecimal` 이고 0보다 커야 한다.

### 현재 API 동작
- `POST /api/admin/usages`
  - `ADMIN` 만 가능
  - 특정 사용자에 대한 월 사용량을 등록한다
- `GET /api/admin/usages`
  - `ADMIN` 만 가능
  - 전체 / 사용자별 / 월별 / 사용자+월별 조회가 가능하다
- `PATCH /api/admin/usages/{usageId}`
  - `ADMIN` 만 가능
  - 아직 청구되지 않은 사용량만 수정할 수 있다
- `GET /api/user/usages`
  - 로그인 사용자만 가능
  - `yearMonth` 파라미터가 없으면 본인 전체 사용량을 최신 월부터 조회한다
  - `yearMonth` 가 있으면 본인 해당 월 사용량만 조회한다

### 서비스 흐름 요약
1. 관리자가 `userId`, `yearMonth`, `usageAmount` 로 등록 요청
2. `UsageService.createUsage()` 가 같은 사용자/월 데이터 존재 여부 확인
3. 대상 사용자 존재 여부 확인
4. `UsageHistory` 저장
5. 사용자는 `GET /api/user/usages` 로 본인 데이터만 조회

### 데이터 흐름
- `UsageHistory` 는 `BillingService.createBilling()` 에서 직접 사용된다.
- 수동 청구 생성 시 `userId + yearMonth` 로 사용량을 찾는다.
- 배치 청구 생성 시 `UsageBillingReader` 가 `yearMonth` 기준 전체 사용량을 읽는다.
- 따라서 `UsageHistory` 의 정확성이 청구 정확성에 바로 연결된다.

### 현재 검증 규칙
- `userId` 는 필수
- `yearMonth` 는 `yyyy-MM`
- `usageAmount` 는 0보다 커야 함
- 같은 사용자 같은 월 중복 등록 금지

### 현재 테스트로 확인된 것
- 관리자는 사용량 등록 가능
- 관리자는 조건별 사용량 조회 가능
- 관리자는 청구 전 사용량 수정 가능
- 사용자는 본인 사용량 조회 가능
- 중복 등록 시 `USAGE_001`
- 이미 청구된 사용량 수정 시 `USAGE_003`
- 일반 사용자는 관리자 등록 API 접근 불가

### 제약사항과 리스크
- 수정 API 는 있지만 청구 전까지만 가능하다.
- 삭제 API 는 없다.
- 조회 API는 페이징이 없어서 데이터가 많아지면 길어질 수 있다.
- `yearMonth` 를 문자열로 두고 있어서 정렬과 형식 의존성이 크다.
- 사용량 등록 시 검침 근거값, 메모, 등록자 정보 같은 감사성 데이터는 없다.
- 청구와 배치가 이 데이터를 바로 쓰므로, 입력 실수가 뒤 도메인으로 전파된다.

### 다음 개선 후보
- 후보 1: 삭제 또는 정정 이력 정책 추가
- 후보 2: 기간 조회와 페이징 보강
- 후보 3: 사용량 등록 이력 또는 비고 컬럼 검토

## 0.3 현재 기준 우선 확인: RatePolicy 실제 상태

`RatePolicy` 는 단순 등록 도메인처럼 보이지만, 실제로는 `Billing`, `Batch` 계산 기준을 결정한다.

### 관련 파일 경로
- `src/main/java/com/publicutility/manager/policy/domain/RatePolicy.java`
- `src/main/java/com/publicutility/manager/policy/dto/RatePolicyCreateRequest.java`
- `src/main/java/com/publicutility/manager/policy/dto/RatePolicyResponse.java`
- `src/main/java/com/publicutility/manager/policy/repository/RatePolicyRepository.java`
- `src/main/java/com/publicutility/manager/policy/service/RatePolicyService.java`
- `src/main/java/com/publicutility/manager/policy/controller/AdminRatePolicyController.java`
- `src/test/java/com/publicutility/manager/policy/RatePolicyIntegrationTest.java`
- `src/main/java/com/publicutility/manager/billing/service/BillingService.java`

### 현재 구조 요약
- 테이블명은 `rate_policy` 이다.
- 정책 항목은 `policyName`, `baseRate`, `unitRate`, `effectiveDate`, `active` 로 구성된다.
- 등록 API와 목록 API만 있다.
- 수정, 비활성화 전용 API, 삭제 API는 없다.

### 현재 API 동작
- `POST /api/admin/policies`
  - `ADMIN` 만 가능
  - 정책 1건 등록
- `GET /api/admin/policies`
  - `ADMIN` 만 가능
  - `effectiveDate desc, policyId desc` 정렬로 목록 조회

### 실제 정책 선택 규칙
- 청구 시점에는 `BillingService` 가 정책을 직접 고른다.
- 선택 조건은 아래와 같다.
1. `active = true`
2. `effectiveDate <= 청구 대상 월의 1일`
3. 그중 `effectiveDate` 가 가장 최신인 정책 1건

즉, 예를 들어 `2026-07` 청구라면 `2026-07-01` 이전에 발효된 활성 정책 중 가장 최근 정책이 선택된다.

### 현재 테스트로 확인된 것
- 관리자는 정책 등록 가능
- 관리자는 정책 목록 조회 가능
- 일반 사용자는 정책 API 접근 불가
- 청구 테스트에서는 해당 월 기준 최신 활성 정책이 사용된다

### 제약사항과 리스크
- 같은 `effectiveDate` 의 활성 정책이 여러 개 있어도 등록이 막히지 않는다.
- 활성 정책이 여러 개여도 서비스에서 정합성 검사를 하지 않는다.
- 비활성화나 교체를 위한 관리 API가 없어서 운영에서 정책 관리가 거칠다.
- 현재는 목록만 보고 어떤 정책이 실제 적용 후보인지 한눈에 알기 어렵다.
- 정책 수정 기능이 없어서 실수 등록 시 새 정책을 다시 만드는 방식으로만 대응해야 한다.

### 다음 개선 후보
- 후보 1: 같은 발효일의 활성 정책 중복 금지
- 후보 2: 정책 비활성화 또는 상태 변경 API 추가
- 후보 3: 현재 적용 중인 정책 조회 API 추가
- 후보 4: 정책 수정 대신 버전형 교체 규칙 명확화

## 0.4 현재 기준 우선 확인: Billing 실제 상태

`Billing` 은 `UsageHistory` 와 `RatePolicy` 를 실제 금액 데이터로 바꾸는 중간 핵심 도메인이다.

### 관련 파일 경로
- `src/main/java/com/publicutility/manager/billing/domain/Billing.java`
- `src/main/java/com/publicutility/manager/billing/domain/BillingStatus.java`
- `src/main/java/com/publicutility/manager/billing/dto/BillingCreateRequest.java`
- `src/main/java/com/publicutility/manager/billing/dto/BillingResponse.java`
- `src/main/java/com/publicutility/manager/billing/repository/BillingRepository.java`
- `src/main/java/com/publicutility/manager/billing/service/BillingService.java`
- `src/main/java/com/publicutility/manager/billing/service/BillingCalculator.java`
- `src/main/java/com/publicutility/manager/billing/controller/AdminBillingController.java`
- `src/main/java/com/publicutility/manager/billing/controller/UserBillingController.java`
- `src/test/java/com/publicutility/manager/billing/BillingIntegrationTest.java`
- `src/main/java/com/publicutility/manager/batch/billing/BillingItemProcessor.java`

### 현재 구조 요약
- 테이블명은 `billing` 이다.
- 같은 사용자의 같은 `yearMonth` 청구는 1건만 허용된다.
- 이 제약은 엔티티 유니크 제약과 서비스 사전 검사로 함께 막고 있다.
- 청구 생성 시 대상 월의 사용량 1건과 적용 가능한 활성 정책 1건이 필요하다.
- 청구 상태는 `BILLED`, `PAID` 로 관리된다.
- `BillingService.prepareBilling()` 는 배치와 수동 청구 생성이 함께 쓰는 공통 준비 로직이다.

### 현재 API 동작
- `POST /api/admin/billings/manual`
  - `ADMIN` 만 가능
  - 특정 사용자와 특정 월의 수동 청구 1건 생성
- `GET /api/admin/billings`
  - `ADMIN` 만 가능
  - 전체 청구 목록 조회
- `GET /api/user/billings`
  - 로그인 사용자만 가능
  - 본인 청구 목록을 최신 월부터 조회

### 서비스 흐름 요약
1. 관리자가 `userId`, `yearMonth` 로 수동 청구 생성 요청
2. `BillingService.createBilling()` 가 같은 사용자/월 청구 중복 여부 확인
3. `UsageHistoryRepository` 에서 해당 사용자와 월의 사용량 조회
4. `RatePolicyRepository` 에서 해당 월 1일 이전까지 발효된 최신 활성 정책 조회
5. `BillingCalculator` 로 총 청구 금액 계산
6. `Billing` 을 `BILLED` 상태로 저장

### 데이터 흐름
- 입력은 `UsageHistory` 와 `RatePolicy` 다.
- 출력은 `Payment` 의 대상이 되는 청구 데이터다.
- 배치 청구 생성도 결국 `prepareBilling(...)` 을 통해 같은 규칙을 공유한다.

### 현재 테스트로 확인된 것
- 관리자는 수동 청구 생성 가능
- 사용자는 본인 청구 조회 가능
- 같은 사용자와 같은 월의 중복 청구는 `BILLING_001`
- 청구 시 해당 월 기준 최신 활성 정책이 선택됨

### 제약사항과 리스크
- 청구 수정 API, 청구 취소 API, 청구 재계산 API는 없다.
- 현재 조회 API는 페이징이 없다.
- `yearMonth` 가 문자열이므로 정렬과 검증은 형식 유지에 의존한다.
- 운영 중 정책 변경 후 이미 생성된 청구를 어떻게 다시 계산할지 규칙이 없다.
- 수동 청구와 배치 청구가 같은 유니크 제약을 공유하므로 운영 순서가 모호하면 "왜 생성되지 않았는지" 설명이 필요하다.

### 다음 개선 후보
- 후보 1: 청구 상세 조회 또는 조건 조회 추가
- 후보 2: 청구 취소/재생성 정책 문서화
- 후보 3: 청구 재계산을 허용할지 여부 결정
- 후보 4: 관리자용 청구 상태 운영 규칙 정리

## 0.5 현재 기준 우선 확인: Payment / Admin 실제 상태

`Payment` 와 `Admin` 은 운영 마감 단계에서 가장 많이 규칙이 필요해지는 영역이다.  
현재 구현은 단순하고 안전한 쪽으로 시작되어 있다.

### 관련 파일 경로
- `src/main/java/com/publicutility/manager/payment/domain/Payment.java`
- `src/main/java/com/publicutility/manager/payment/domain/PaymentStatus.java`
- `src/main/java/com/publicutility/manager/payment/dto/PaymentCreateRequest.java`
- `src/main/java/com/publicutility/manager/payment/dto/PaymentResponse.java`
- `src/main/java/com/publicutility/manager/payment/repository/PaymentRepository.java`
- `src/main/java/com/publicutility/manager/payment/service/PaymentService.java`
- `src/main/java/com/publicutility/manager/payment/controller/UserPaymentController.java`
- `src/main/java/com/publicutility/manager/payment/controller/AdminPaymentController.java`
- `src/main/java/com/publicutility/manager/user/controller/AdminUserController.java`
- `src/main/java/com/publicutility/manager/admin/service/AdminService.java`
- `src/test/java/com/publicutility/manager/payment/PaymentIntegrationTest.java`
- `src/test/java/com/publicutility/manager/admin/AdminIntegrationTest.java`

### 현재 Payment 구조 요약
- 테이블명은 `payment` 이다.
- 납부는 현재 `청구 1건당 1회 완료` 모델이다.
- `PaymentService.pay()` 는 이미 납부된 청구이거나 이미 결제 레코드가 있으면 다시 납부하지 못하게 막는다.
- 납부 성공 시 `Payment` 저장과 함께 `Billing` 상태를 `PAID` 로 바꾼다.
- `paidAmount` 는 현재 `billing.totalAmount` 와 반드시 같아야 하며, 다르면 `PAYMENT_002` 로 실패한다.

### 현재 Payment API 동작
- `POST /api/user/payments`
  - 로그인 사용자만 가능
  - 본인 청구에 대해서만 납부 가능
- `GET /api/user/payments`
  - 로그인 사용자만 가능
  - 본인 납부 내역 조회
- `POST /api/admin/payments`
  - `ADMIN` 만 가능
  - 관리자 대납 또는 수기 납부 등록처럼 동작
- `GET /api/admin/payments`
  - `ADMIN` 만 가능
  - 전체 납부 내역 조회

### 현재 Admin 구조 요약
- 관리자 서비스는 지금 기준으로 사용자 관리 중심이다.
- `AdminService` 는 사용자 목록 페이징 조회와 상태 변경만 담당한다.
- 청구 관리, 납부 관리, 정책 관리는 각 도메인 컨트롤러로 흩어져 있다.
- 즉, "관리자 기능" 이라는 업무 관점은 있지만, 코드 구조는 도메인별 관리 방식이다.

### 현재 관리자 조회 API 범위
- `GET /api/admin/users`
  - 페이징 지원
  - 현재는 전체 사용자 목록 조회만 지원하고, 역할/상태/이름 검색은 없다
- `GET /api/admin/usages`
  - `userId`, `yearMonth` 조건 조회 지원
  - 페이징은 없다
- `GET /api/admin/policies`
  - 전체 정책 목록 조회
  - 페이징과 조건 검색은 없다
- `GET /api/admin/policies/current?yearMonth=...`
  - 특정 월 기준 적용 정책 1건 조회
- `GET /api/admin/billings`
  - 전체 청구 목록 조회
  - 사용자별/월별/상태별 조회와 페이징은 없다
- `GET /api/admin/payments`
  - 전체 납부 목록 조회
  - 사용자별/청구별/기간별 조회와 페이징은 없다
- `POST /api/admin/batch/billings`
  - 조회 API는 아니고 월별 청구 배치 실행용이다

### 현재 테스트로 확인된 것
- 사용자는 본인 청구만 납부 가능
- 다른 사용자의 청구 납부 시도는 `AUTH_003`
- 중복 납부는 `PAYMENT_001`
- 납부 후 본인 청구 상태가 `PAID` 로 바뀜
- 관리자는 사용자 목록 조회와 상태 변경 가능
- 사용자 목록은 페이징 응답으로 반환됨

### 제약사항과 리스크
- 부분 납부, 분할 납부, 환불, 납부 취소는 아직 없다.
- 현재 납부 정책은 `청구 1건당 1회 완납` 으로 고정한다.
- `paymentMethod` 는 문자열이라 허용값 관리 규칙이 약하다.
- 관리자 기능이 여러 컨트롤러에 분산되어 있어 초보자 기준으로는 "관리 기능이 어디에 있는지" 한 번에 보기 어렵다.
- 납부 취소가 없으므로 잘못 처리된 납부는 현재 코드만으로 되돌릴 수 없다.
- 환불/취소를 열려면 `PaymentStatus`, `BillingStatus`, 관리자 정정 흐름, 감사성 데이터까지 함께 다시 설계해야 한다.
- 관리자 조회 API의 응답 형태가 도메인마다 다르다.
- 현재는 사용자 목록만 `Page` 이고, 나머지 관리 조회는 대부분 전체 리스트라 데이터가 커지면 운영 화면이 무거워질 수 있다.
- 청구와 납부는 운영상 자주 필터링이 필요하지만, 현재는 `userId`, `yearMonth`, `status`, 기간 검색이 없다.

### 현재 운영 정책 고정안
- 지금 단계에서는 부분 납부를 지원하지 않는다.
- 지금 단계에서는 환불과 납부 취소를 지원하지 않는다.
- 금액 검증은 `paidAmount == billing.totalAmount` 로 단순하게 유지한다.
- 이 정책은 `Billing`, `Payment`, `Admin` 구조가 더 커지기 전까지 유지한다.

### 다음 개선 후보
- 후보 1: 관리자 운영 화면 기준으로 조회 API 범위 재정리
- 후보 2: `paymentMethod` 허용값 관리 방식 정리
- 후보 3: 환불/취소가 정말 필요해질 때 별도 phase 문서 작성

### 관리자 조회 API 다음 정리 기준
- 1순위: `billings`, `payments` 에 최소 조건 검색 추가 여부 결정
- 2순위: 리스트형 관리 API에 페이징을 어디까지 붙일지 결정
- 3순위: 관리자 화면에서 자주 보는 기준인 `userId`, `yearMonth`, `status`, 기간 필터를 우선 후보로 본다
- 4순위: 구현 전에는 먼저 "운영자가 실제로 어떤 목록을 자주 보는가"를 문서에 고정하는 것이 안전하다

## 0.6 현재 기준 우선 확인: Frontend 실제 상태

현재 저장소에는 `frontend` 디렉터리가 있고, `Next.js` 기반 프론트가 이미 연결되어 있다.  
즉, 브라우저에서 사용할 UI 레이어는 초안 수준을 넘어서 조회/입력/배치 실행까지 가능한 상태다.

### 관련 파일 경로
- `frontend/package.json`
- `frontend/next.config.ts`
- `frontend/src/app/layout.tsx`
- `frontend/src/app/page.tsx`
- `frontend/src/app/login/page.tsx`
- `frontend/src/app/signup/page.tsx`
- `frontend/src/app/me/page.tsx`
- `frontend/src/app/user/usages/page.tsx`
- `frontend/src/app/user/billings/page.tsx`
- `frontend/src/app/user/payments/page.tsx`
- `frontend/src/app/admin/users/page.tsx`
- `frontend/src/app/admin/usages/page.tsx`
- `frontend/src/app/admin/policies/page.tsx`
- `frontend/src/app/admin/billings/page.tsx`
- `frontend/src/app/admin/payments/page.tsx`
- `frontend/src/app/admin/batch/page.tsx`
- `frontend/src/components/SessionBar.tsx`
- `frontend/src/components/TopNavigation.tsx`
- `frontend/src/lib/api.ts`
- `src/main/java/com/publicutility/manager/SecurityConfig.java`
- `src/main/java/com/publicutility/manager/auth/controller/AuthController.java`
- `src/main/java/com/publicutility/manager/user/controller/UserController.java`
- `src/main/java/com/publicutility/manager/user/controller/AdminUserController.java`
- `src/main/java/com/publicutility/manager/usage/controller/UserUsageController.java`
- `src/main/java/com/publicutility/manager/usage/controller/AdminUsageController.java`
- `src/main/java/com/publicutility/manager/policy/controller/AdminRatePolicyController.java`
- `src/main/java/com/publicutility/manager/billing/controller/UserBillingController.java`
- `src/main/java/com/publicutility/manager/billing/controller/AdminBillingController.java`
- `src/main/java/com/publicutility/manager/payment/controller/UserPaymentController.java`
- `src/main/java/com/publicutility/manager/payment/controller/AdminPaymentController.java`
- `src/main/java/com/publicutility/manager/batch/common/AdminBatchController.java`
- `src/main/resources/application.yaml`

### 현재 구조 요약
- 프론트는 `Next.js`, 백엔드는 `Spring Boot` 로 분리되어 있다.
- 프론트 기본 포트는 `3000`, 백엔드 기본 포트는 `8080` 이다.
- 프론트는 `/api` 요청을 백엔드 `http://127.0.0.1:8080/api` 로 프록시한다.
- 인증은 JWT가 아니라 세션 기반이다.
- `SecurityConfig` 에서 `csrf` 는 비활성화되어 있다.
- CORS 설정은 아직 없지만, 현재 프론트는 개발 프록시 구조로 이를 우회한다.

### 현재 프론트 구현 범위 요약
- 공용 화면
  - 홈
  - 로그인
  - 회원가입
  - 내 정보
- 사용자 화면
  - 내 사용량 조회
  - 내 청구 조회
  - 내 납부 조회
- 관리자 화면
  - 사용자 목록/상태 변경
  - 사용량 조회/등록/수정
  - 정책 조회/등록/활성 상태 변경
  - 청구 조회/수동 청구 생성
  - 납부 조회/관리자 대납 등록
  - 배치 실행
- 공통 UX
  - 세션 바
  - 역할별 네비게이션
  - 세션/권한 가드
  - 공통 피드백 메시지
  - 공통 페이지네이션
  - 프론트 입력 검증

### 프론트에서 바로 써야 하는 핵심 API
- `POST /api/auth/signup`
- `POST /api/auth/login`
- `POST /api/auth/logout`
- `GET /api/user/me`
- `GET /api/user/usages`
- `GET /api/user/billings`
- `GET /api/user/payments`
- `GET /api/admin/users`
- `PATCH /api/admin/users/{userId}/status`
- `GET /api/admin/usages`
- `POST /api/admin/usages`
- `PATCH /api/admin/usages/{usageId}`
- `GET /api/admin/policies`
- `GET /api/admin/policies/current`
- `POST /api/admin/policies`
- `PATCH /api/admin/policies/{policyId}/active`
- `GET /api/admin/billings`
- `POST /api/admin/billings/manual`
- `GET /api/admin/payments`
- `POST /api/admin/payments`
- `POST /api/admin/batch/billings`

### 프론트 설계에 바로 영향을 주는 제약사항
- 세션 기반이므로 `fetch` 나 `axios` 요청 시 쿠키 포함 설정이 필요하다.
- CORS 설정이 없으므로 처음에는 같은 출처 구조 또는 개발 프록시를 더 우선 후보로 보는 편이 안전하다.
- 관리자/일반 사용자 메뉴 분리는 가능하지만, 최종 권한 검사는 항상 백엔드가 한다.
- 응답은 `ApiResponse<T>` 래퍼를 사용하므로 프론트 공통 API 클라이언트에서 이를 먼저 풀어야 한다.
- 인증 실패와 권한 실패는 각각 `401`, `403` 으로 내려오므로 페이지 라우팅 규칙에 반영해야 한다.

### 현재 시점 추천 방향
- 프론트 기능 자체는 1차 범위를 대부분 채웠으므로, 다음에는 `실사용 점검` 과 `문서 정리` 가 우선이다.
- 특히 로컬 실행 방법, 관리자 계정 준비 방법, 역할별 화면 규칙을 초보자 기준으로 더 명확히 남겨두는 편이 좋다.
- 이후 UI 를 더 다듬더라도 공통 컴포넌트와 검증 규칙을 유지한 채 미세 조정으로 가는 편이 안전하다.

### 현재 프론트 UI 상태 추가 메모
- 초기의 무거운 베이지 톤은 걷어내고, 밝은 블루/화이트 기반 서비스형 톤으로 1차 정리했다.
- 홈 화면은 히어로 중심 구조로 단순화했고, 메인 헤드라인은 한 단계 줄여 과하게 커 보이지 않게 맞췄다.
- 상단 네비게이션은 역할 기준으로 축소했다.
  - 비로그인: 역할 배너 없음
  - `USER`: `User` 배너만 표시
  - `ADMIN`: `Admin` 배너만 표시
- 로그인/회원가입 버튼은 상단 헤더가 아니라 `SessionBar` 안에만 보이도록 정리했다.
- 좌측 상단 `PubManager` 브랜드는 항상 홈 `/` 로 이동한다.
- 로그인 성공 후 기본 이동 경로는 홈 `/` 이다.

### 프론트 리디자인 시 주의점
- `토스 느낌` 은 참고 방향으로만 사용하고, 실제 UI를 복제하면 안 된다.
- 따라서 목표는 `직접 복제` 가 아니라 `깔끔한 금융/서비스형 톤` 으로 재해석하는 것이다.
- 기능 구조는 유지하고, 정보 위계와 시각 언어만 정리하는 쪽이 안전하다.
- 먼저 `layout`, `home`, 공통 `button/card/form/table` 토큰을 다시 잡고, 그다음 개별 페이지로 확장하는 순서가 적절하다.

---

# 1. 프로젝트 개요

## 1.1 프로젝트명

**공공 사용량·요금 관리 시스템**

영문명: **Public Utility Usage & Billing Management System**

---

## 1.2 프로젝트 한 줄 설명

사용자의 월별 사용량을 기록하고, 요금 정책에 따라 요금을 계산하며, 사용자와 관리자의 권한을 분리하고, 월말 정산을 배치로 자동 처리하는 **공공기관 업무형 백엔드 시스템**이다.

---

## 1.3 프로젝트를 선택한 이유

이 프로젝트는 단순 CRUD 프로젝트보다 훨씬 실무형이다.  
특히 다음 두 유형의 조직을 준비할 때 잘 맞는다.

### (1) 에너지·인프라 공기업형 시스템
예:
- 전기 사용량 관리
- 가스 사용량 관리
- 수도 사용량 관리
- 설비 운영 데이터 관리
- 요금 고지 및 납부 처리

### (2) 금융·정산형 시스템
예:
- 정산 데이터 처리
- 청구 내역 생성
- 납부 상태 관리
- 배치 기반 월말 마감 처리

즉, 이 프로젝트 하나로 다음 역량을 동시에 보여줄 수 있다.

- Java / Spring Boot 기반 백엔드 설계
- SQL / DB 모델링
- 보안 설계
- 권한 분리
- 트랜잭션 처리
- 배치 처리
- 정산 로직 설계

---

## 1.4 프로젝트 목표

이 프로젝트의 핵심 목표는 다음과 같다.

1. **실무형 백엔드 구조를 이해한다.**
2. **공공기관 업무 시스템에 가까운 구조를 설계한다.**
3. **인증(Authentication)과 인가(Authorization)를 실제로 구현한다.**
4. **정규화된 RDB 모델을 설계한다.**
5. **사용량 → 요금 계산 → 청구 생성 → 납부 처리 흐름을 만든다.**
6. **Spring Batch를 활용해 정산 자동화를 구현한다.**
7. **면접에서 설명하기 쉬운 프로젝트를 만든다.**

---

# 2. 비즈니스 배경과 문제 정의

## 2.1 어떤 문제를 해결하는 시스템인가

현실의 공공기관이나 대규모 서비스에서는 단순히 데이터를 저장하는 것만으로 끝나지 않는다.  
특정 시점에 데이터를 집계하고, 규칙에 따라 계산하고, 결과를 저장하고, 사용자별로 조회하고, 관리자만 수정할 수 있게 해야 한다.

예를 들어 다음과 같은 업무가 있다.

- 매월 사용자별 전력 사용량 저장
- 월별 요금 계산
- 새 요금 정책 적용
- 청구 내역 생성
- 납부 상태 반영
- 월말 정산 자동 처리

이런 작업은 일반적인 게시판 프로젝트보다 훨씬 더 업무형 시스템에 가깝다.

---

## 2.2 기존 방식의 문제점

만약 이런 업무를 수작업으로 처리한다면 문제가 많다.

### 문제 1. 데이터 누락 가능성
엑셀이나 수동 입력에 의존하면 사용량 누락, 중복 등록이 발생할 수 있다.

### 문제 2. 요금 계산 오류
요금 정책이 바뀌었는데 옛 정책으로 계산하거나, 계산식이 일관되지 않을 수 있다.

### 문제 3. 권한 통제 미흡
일반 사용자가 관리자 기능에 접근하면 큰 문제가 된다.

### 문제 4. 정산 작업의 반복성
매월 같은 작업을 반복하는 것은 비효율적이며 오류 가능성이 높다.

### 문제 5. 감사 추적 부족
누가 언제 어떤 데이터를 등록/수정했는지 확인이 어려워질 수 있다.

---

## 2.3 프로젝트가 해결하는 방식

이 시스템은 위 문제를 다음 방식으로 해결한다.

- 사용량 데이터를 구조화된 DB에 저장
- 역할 기반 권한 관리 도입
- 요금 정책 테이블 분리
- 계산 로직 서비스화
- 정산 작업 배치 자동화
- 상태값 기반 청구/납부 관리
- 향후 감사 로그 확장 가능하도록 설계

---

# 3. 전체 시스템 개요

## 3.1 시스템이 제공하는 핵심 기능

### 사용자 기능
- 회원가입
- 로그인
- 내 정보 조회
- 내 월별 사용량 조회
- 내 청구/납부 내역 조회

### 관리자 기능
- 사용자 목록 조회
- 사용자 상태 관리
- 사용량 등록/수정/삭제
- 요금 정책 등록/변경
- 정산 실행
- 전체 청구 내역 조회
- 통계/집계 조회

### 배치 기능
- 월말 사용량 집계
- 정책 기반 요금 계산
- 청구서 생성
- 미납 상태 반영
- 중복 청구 방지

---

## 3.2 시스템 사용 시나리오

### 시나리오 A. 일반 사용자
1. 사용자가 회원가입한다.
2. 로그인한다.
3. 자신의 사용량 데이터를 조회한다.
4. 해당 월의 청구 금액을 확인한다.
5. 납부 완료 시 상태를 확인한다.

### 시나리오 B. 관리자
1. 관리자가 로그인한다.
2. 특정 사용자에 대한 월별 사용량을 등록한다.
3. 새 요금 정책을 등록한다.
4. 월말 정산 배치를 실행한다.
5. 전체 청구 결과를 점검한다.

### 시나리오 C. 시스템 자동 실행
1. 정해진 날짜에 Spring Batch Job이 시작된다.
2. 아직 청구되지 않은 월별 사용량 데이터를 읽는다.
3. 적용 가능한 최신 요금 정책을 조회한다.
4. 사용자별 청구 금액을 계산한다.
5. billing 테이블에 청구 데이터를 저장한다.

---

# 4. 기술 스택과 선택 이유

## 4.1 Java

### 선택 이유
- 공기업/기업 전산 실무에서 널리 사용된다.
- Spring 생태계와 결합이 강력하다.
- 객체지향 설계, 계층형 구조, 예외 처리, 트랜잭션 등의 개념을 학습하기 좋다.

---

## 4.2 Spring Boot

### 선택 이유
- 빠르게 백엔드 애플리케이션을 구성할 수 있다.
- 의존성 관리가 편리하다.
- 내장 서버, 설정 단순화, 자동 구성으로 생산성이 높다.
- 실무에서 매우 많이 사용한다.

### 프로젝트 내 역할
- 웹 애플리케이션의 실행 기반
- API 제공
- 계층 구조 구성
- 설정, 빈 관리, 트랜잭션 연동

---

## 4.3 Spring Security

### 선택 이유
- 인증/인가를 표준적인 방식으로 구현할 수 있다.
- 비밀번호 암호화, URL 접근 제어, 권한 기반 제어에 적합하다.
- 공공기관/기업 업무 시스템에서 필수적인 보안 구조를 보여줄 수 있다.

### 프로젝트 내 역할
- 로그인 처리
- 사용자 인증
- 관리자/일반 사용자 권한 분리
- 보안 필터 체인 관리

### 현재 구현 메모
- 실제 구현은 세션 기반 인증이다.
- `/api/auth/**` 는 공개, `/api/user/**` 는 인증 필요, `/api/admin/**` 는 `ADMIN` 권한 필요로 동작한다.

---

## 4.4 JPA / Hibernate

### 선택 이유
- 객체와 DB 테이블을 매핑하여 개발 생산성을 높인다.
- Repository 패턴으로 데이터 접근 계층을 깔끔하게 분리할 수 있다.
- 엔티티 중심 설계가 가능하다.

### 프로젝트 내 역할
- Users, UsageHistory, RatePolicy, Billing, Payment 등의 엔티티 관리
- CRUD 및 쿼리 수행
- 연관관계 매핑

---

## 4.5 PostgreSQL 또는 MySQL

### 선택 이유
- 관계형 데이터 모델링에 적합하다.
- 정산, 청구, 납부처럼 일관성이 중요한 데이터 처리에 적합하다.
- SQL 학습 및 실무형 구조 설명에 유리하다.

---

## 4.6 Spring Batch

### 선택 이유
- 대량 데이터 처리와 반복 업무 자동화에 적합하다.
- 월말 정산 같은 배치성 업무를 구현할 수 있다.
- Reader / Processor / Writer 구조를 학습할 수 있다.

---

## 4.7 Swagger / OpenAPI

### 선택 이유
- API 문서를 자동화할 수 있다.
- 면접/포트폴리오에서 API 구조를 명확하게 보여주기 좋다.
- 프론트엔드/협업 관점에서도 장점이 있다.

### 현재 구현 메모
- 실제 코드에는 Swagger/OpenAPI 의존성과 설정이 추가되어 있다.
- 문서 엔드포인트는 `/swagger-ui/index.html`, `/v3/api-docs` 로 접근 가능하다.

---

# 5. 시스템 아키텍처

## 5.1 계층형 아키텍처

이 프로젝트는 전형적인 **계층형 아키텍처(Layered Architecture)** 로 설계한다.

구성은 다음과 같다.

- Presentation Layer
- Security Layer
- Service Layer
- Persistence Layer
- Batch Layer
- Database Layer

---

## 5.2 각 계층의 역할

### 5.2.1 Presentation Layer
예:
- Controller
- Request/Response DTO

역할:
- HTTP 요청 수신
- 요청 검증
- 응답 반환

### 5.2.2 Security Layer
예:
- SecurityConfig
- UserDetailsService
- PasswordEncoder
- Filter

역할:
- 인증 처리
- 인가 처리
- 접근 통제
- 보안 정책 적용

### 5.2.3 Service Layer
예:
- AuthService
- UsageService
- BillingService
- PaymentService
- AdminService

역할:
- 핵심 비즈니스 로직 처리
- 트랜잭션 경계 설정
- 정책 적용

### 5.2.4 Persistence Layer
예:
- JPA Repository
- Query Methods
- Custom Query

역할:
- DB 접근
- 엔티티 조회/저장
- 데이터 영속성 관리

### 5.2.5 Batch Layer
예:
- BillingJobConfig
- ItemReader
- ItemProcessor
- ItemWriter

역할:
- 월말 정산 자동화
- 대량 데이터 순차 처리
- 실패 시 재처리 전략 적용

현재 구현 메모:
- 현재 배치는 `billingJob` 하나를 중심으로 구현되어 있다.
- 테스트 프로필에서는 Spring Batch 메타 테이블을 자동 생성하도록 설정되어 있다.

### 5.2.6 Database Layer
역할:
- 사용자/사용량/정책/청구/결제 데이터 저장
- 무결성 유지
- 인덱스, 제약조건 적용

---

## 5.3 전체 흐름 요약

1. 사용자가 로그인 요청을 보낸다.
2. Spring Security가 인증을 처리한다.
3. 인증 성공 후 권한에 맞는 API만 접근 가능하다.
4. 관리자는 사용량을 등록하고 정책을 관리한다.
5. 배치가 사용량을 읽고 요금을 계산한다.
6. 계산 결과가 청구 테이블에 저장된다.
7. 사용자는 자신의 청구 내역을 조회한다.

---

# 6. 인증(Authentication)과 인가(Authorization)

## 6.1 인증이란

인증(Authentication)은 **사용자가 누구인지 확인하는 과정**이다.  
쉽게 말하면 “이 사용자가 정말 로그인하려는 그 사람인가?”를 확인하는 것이다.

### 예
- 아이디/비밀번호 로그인
- 토큰 검증
- 세션 기반 사용자 식별

---

## 6.2 인가란

인가(Authorization)는 **인증된 사용자가 무엇을 할 수 있는지 결정하는 과정**이다.  
즉, 로그인은 되었지만 어떤 기능까지 허용할지를 결정한다.

### 예
- 일반 사용자는 본인 정보만 조회 가능
- 관리자는 전체 사용자 데이터 조회 가능
- 관리자만 요금 정책 등록 가능

---

## 6.3 이 프로젝트에서의 인증 방식

이 프로젝트는 기본적으로 **Spring Security 기반 로그인 인증**을 사용한다.  
구현 방식은 두 가지 방향이 가능하다.

### 방법 A. 세션 기반 인증
- 로그인 성공 시 서버가 세션 생성
- 클라이언트는 세션 ID를 보관
- 요청 시 세션으로 사용자 식별

### 방법 B. JWT 기반 인증
- 로그인 성공 시 토큰 발급
- 클라이언트는 토큰 저장
- 요청 시 Authorization 헤더로 전송

초기 프로젝트는 구현 난이도와 설명 편의성을 고려해 **세션 기반**으로 시작해도 좋고,  
포트폴리오 확장성을 고려하면 **JWT 방식**도 좋다.

현재 코드베이스는 **세션 기반 인증**으로 구현되어 있다.

---

## 6.4 권한(Role) 설계

이 프로젝트는 최소 두 가지 권한을 둔다.

### USER
- 본인 프로필 조회
- 본인 사용량 조회
- 본인 청구/납부 내역 조회

### ADMIN
- 사용자 관리
- 전체 사용량 관리
- 요금 정책 관리
- 정산 작업 실행
- 전체 청구 내역 조회

---

## 6.5 권한 분리가 중요한 이유

공공기관/업무 시스템에서는 권한 분리가 매우 중요하다.  
예를 들어 일반 사용자가 요금 정책을 바꾸거나 남의 청구 내역을 조회할 수 있으면 보안 사고가 발생한다.

따라서 이 프로젝트에서는 다음과 같이 설계한다.

- `/api/auth/**` : 모두 접근 가능
- `/api/user/**` : USER 이상
- `/api/admin/**` : ADMIN만 가능

---

## 6.6 비밀번호 저장 방식

비밀번호는 절대 평문으로 저장하면 안 된다.  
반드시 **BCryptPasswordEncoder** 같은 해시 함수를 사용해 암호화해서 저장해야 한다.

### 이유
- DB 유출 시 피해를 줄일 수 있다.
- Spring Security 표준 방식과 맞는다.
- 면접에서 반드시 설명할 수 있어야 하는 기본 보안 포인트다.

---

# 7. 도메인 모델 설계

## 7.1 핵심 도메인

이 프로젝트의 핵심 도메인은 다음과 같다.

1. User
2. UsageHistory
3. RatePolicy
4. Billing
5. Payment

각 도메인은 서로 역할이 다르며, 책임을 분리해 설계해야 한다.

---

## 7.2 User

### 역할
시스템을 사용하는 계정 정보이다.

### 주요 속성
- userId
- loginId
- password
- name
- role
- createdAt
- updatedAt
- status

### 왜 필요한가
시스템의 모든 기능은 결국 어떤 사용자에 속하는 데이터인지 구분해야 한다.  
사용량, 청구, 납부도 모두 사용자와 연결된다.

---

## 7.3 UsageHistory

### 역할
월별 사용량 데이터를 저장한다.

### 주요 속성
- usageId
- userId
- yearMonth
- usageAmount
- createdAt
- updatedAt
- inputSource

### 왜 필요한가
사용량은 요금 계산의 기준이 되므로 별도 테이블로 정리해야 한다.  
특정 월의 사용량이 나중에 변경될 수도 있으므로 이력 개념이 중요하다.

---

## 7.4 RatePolicy

### 역할
요금 계산 기준을 저장한다.

### 주요 속성
- policyId
- baseRate
- unitRate
- effectiveDate
- policyName
- isActive

### 왜 필요한가
요금 정책은 바뀔 수 있다.  
사용량 데이터와 요금 정책을 한 테이블에 섞어 넣으면 변경 이력 관리가 어렵다.  
정책을 별도 분리하면 특정 시점 기준으로 어떤 정책이 적용되었는지 설명하기 쉬워진다.

---

## 7.5 Billing

### 역할
사용량과 정책을 바탕으로 계산된 **청구 결과**를 저장한다.

### 주요 속성
- billingId
- userId
- yearMonth
- totalAmount
- policyId
- status
- billedAt

### 왜 필요한가
청구는 계산 결과물이다.  
사용량 원본과 청구 결과를 분리해야 재계산, 감사, 조회가 용이하다.

---

## 7.6 Payment

### 역할
청구서에 대한 실제 납부 정보를 저장한다.

### 주요 속성
- paymentId
- billingId
- paidAmount
- paidAt
- paymentStatus
- paymentMethod

### 왜 필요한가
청구와 납부는 다르다.  
청구는 “내야 할 금액”, 납부는 “실제로 낸 기록”이다.  
둘을 분리해야 미납, 부분납, 납부완료 같은 상태 관리가 가능하다.

---

# 8. DB 설계 상세

## 8.1 테이블 설계 원칙

이 프로젝트는 다음 원칙으로 테이블을 설계한다.

1. 역할이 다른 데이터는 분리한다.
2. 계산 원본과 계산 결과는 분리한다.
3. 상태값은 명시적으로 관리한다.
4. 중복을 줄이고 정규화한다.
5. 조회 성능이 필요한 컬럼에는 인덱스를 고려한다.

---

## 8.2 users 테이블

### 목적
사용자 계정과 권한 정보 저장

### 예시 컬럼
- user_id BIGINT PK
- login_id VARCHAR UNIQUE NOT NULL
- password VARCHAR NOT NULL
- name VARCHAR NOT NULL
- role VARCHAR NOT NULL
- status VARCHAR NOT NULL
- created_at TIMESTAMP
- updated_at TIMESTAMP

### 제약
- login_id는 중복 불가
- role은 USER, ADMIN만 허용
- status는 ACTIVE, INACTIVE 등으로 제한 가능

---

## 8.3 usage_history 테이블

### 목적
월별 사용량 저장

### 예시 컬럼
- usage_id BIGINT PK
- user_id BIGINT FK
- year_month VARCHAR(7) NOT NULL
- usage_amount DECIMAL NOT NULL
- created_at TIMESTAMP
- updated_at TIMESTAMP

### 설계 포인트
- user_id + year_month 조합에 유니크 제약을 둘 수 있다.
- 같은 사용자 같은 월에 사용량이 중복 등록되지 않게 할 수 있다.

---

## 8.4 rate_policy 테이블

### 목적
요금 정책 저장

### 예시 컬럼
- policy_id BIGINT PK
- policy_name VARCHAR NOT NULL
- base_rate DECIMAL NOT NULL
- unit_rate DECIMAL NOT NULL
- effective_date DATE NOT NULL
- is_active BOOLEAN NOT NULL
- created_at TIMESTAMP

### 설계 포인트
- effective_date 기준으로 적용 정책을 찾는다.
- 정책 이력 관리가 가능하다.

---

## 8.5 billing 테이블

### 목적
청구 내역 저장

### 예시 컬럼
- billing_id BIGINT PK
- user_id BIGINT FK
- policy_id BIGINT FK
- year_month VARCHAR(7) NOT NULL
- total_amount DECIMAL NOT NULL
- status VARCHAR NOT NULL
- billed_at TIMESTAMP
- created_at TIMESTAMP

### 상태 예시
- READY
- BILLED
- PAID
- OVERDUE
- CANCELED

### 설계 포인트
- user_id + year_month 조합에 중복 청구 방지 제약 고려
- 배치 재실행 시 중복 생성 방지가 중요

---

## 8.6 payment 테이블

### 목적
실제 납부 정보 저장

### 예시 컬럼
- payment_id BIGINT PK
- billing_id BIGINT FK
- paid_amount DECIMAL NOT NULL
- paid_at TIMESTAMP
- payment_status VARCHAR NOT NULL
- payment_method VARCHAR
- created_at TIMESTAMP

### 설계 포인트
- billing과 1:1 또는 1:N 구조를 선택할 수 있다.
- 부분 납부를 허용하면 1:N이 유리하다.
- 단순 프로젝트면 1:1로 시작해도 괜찮다.

현재 구현 메모:
- 현재는 서비스 로직으로 `1건 청구당 1건 납부`를 보장한다.
- DB 레벨 `billing_id unique` 제약은 아직 별도로 추가하지 않았다.

---

## 8.7 추천 인덱스

- users(login_id)
- usage_history(user_id, year_month)
- billing(user_id, year_month)
- rate_policy(effective_date)
- payment(billing_id)

---

# 9. 엔티티 관계 설계

## 9.1 관계 요약

- User 1 : N UsageHistory
- User 1 : N Billing
- RatePolicy 1 : N Billing
- Billing 1 : 1 또는 1 : N Payment

---

## 9.2 왜 이렇게 설계하는가

### User ↔ UsageHistory
한 사용자는 여러 달의 사용량을 가질 수 있다.

### User ↔ Billing
한 사용자는 여러 달의 청구 내역을 가질 수 있다.

### RatePolicy ↔ Billing
같은 요금 정책이 여러 사용자 청구에 적용될 수 있다.

### Billing ↔ Payment
청구 1건에 대해 1회 납부만 허용하면 1:1, 부분 납부 허용 시 1:N으로 확장 가능하다.

---

# 10. 요금 계산 로직 상세

## 10.1 기본 계산 공식

가장 단순한 공식은 다음과 같다.

`총요금 = 기본요금 + (사용량 × 단가)`

예:
- 기본요금 = 1000원
- 단가 = 50원
- 사용량 = 20

계산:
- 총요금 = 1000 + (20 × 50) = 2000원

---

## 10.2 왜 정책 테이블을 분리하는가

요금 계산은 시간이 지나면 정책이 바뀔 수 있다.

예:
- 2026년 1월 이전: 단가 50원
- 2026년 2월 이후: 단가 55원

이때 각 청구 건이 어떤 정책을 사용했는지 남겨야 한다.  
그래서 `billing.policy_id`를 저장해 두면 나중에 계산 근거를 설명할 수 있다.

---

## 10.3 복잡한 계산으로 확장 가능

초기 버전은 단순 계산으로 시작하되, 다음 로직으로 확장 가능하다.

- 누진 요금
- 계절별 요금
- 할인 정책
- 복지 할인
- 산업용/가정용 구분
- 부가세 추가
- 연체료 반영

즉, `BillingCalculator` 같은 별도 계산 클래스를 두고 전략 패턴으로 확장할 수도 있다.

---

## 10.4 계산 시 주의할 점

1. 소수점 처리 규칙
2. 정책 적용 기준일
3. 중복 계산 방지
4. 이미 청구된 데이터 재계산 여부
5. 배치 재실행 시 멱등성 보장

현재 구현 메모:
- 현재 계산 로직은 `원 단위 절사(RoundingMode.DOWN)` 를 사용한다.

---

# 11. 트랜잭션 설계

## 11.1 트랜잭션이 필요한 이유

정산이나 청구 생성은 여러 단계 작업을 포함한다.

예:
1. 사용량 조회
2. 정책 조회
3. 요금 계산
4. billing 저장
5. 상태 업데이트

이 과정 중 하나라도 실패하면 데이터가 어중간하게 남으면 안 된다.  
그래서 트랜잭션이 필요하다.

---

## 11.2 어떤 곳에 @Transactional을 적용할까

### 예시 1. 사용량 등록
- 사용량 저장
- 중복 검증
- 감사 로그 저장

### 예시 2. 청구 생성
- 정책 조회
- 금액 계산
- billing 저장

### 예시 3. 납부 처리
- payment 저장
- billing 상태 변경

---

## 11.3 롤백이 필요한 경우

예:
- 존재하지 않는 사용자에게 청구 생성 시도
- 정책 조회 실패
- DB 저장 중 예외 발생
- 중복 청구 검증 실패

이 경우 전체 작업을 롤백해야 한다.

---

# 12. 예외 처리 전략

## 12.1 왜 예외 처리가 중요한가

실무 시스템은 정상 흐름만 처리하면 안 된다.  
다음과 같은 비정상 상황을 반드시 고려해야 한다.

- 로그인 실패
- 권한 부족
- 존재하지 않는 사용자 조회
- 중복 사용량 등록
- 이미 청구된 월에 재청구 시도
- 납부되지 않은 청구를 잘못 갱신

---

## 12.2 예외 처리 방식

### 방법
- 커스텀 예외 클래스 정의
- 전역 예외 처리기 `@RestControllerAdvice` 사용
- 공통 에러 응답 포맷 사용

### 예시 에러 응답
- timestamp
- code
- message
- path

현재 구현 메모:
- 실제 코드에는 `BillingNotFoundException`, `AlreadyPaidBillingException`, `DuplicateLoginIdException` 등도 추가되어 있다.

---

## 12.3 대표 예외 종류

- UserNotFoundException
- DuplicateUsageException
- UnauthorizedAccessException
- BillingAlreadyExistsException
- InvalidPolicyException

---

# 13. API 설계 상세

## 13.1 API 설계 원칙

1. 리소스 중심 URL 사용
2. 역할이 드러나는 경로 사용
3. 요청/응답 DTO 분리
4. 상태 코드 명확히 사용
5. 보안상 민감 데이터는 노출하지 않음

---

## 13.2 인증 API

### 회원가입
`POST /api/auth/signup`

요청:
- loginId
- password
- name

응답:
- userId
- loginId
- role
- createdAt

### 로그인
`POST /api/auth/login`

요청:
- loginId
- password

응답:
- accessToken 또는 세션 생성 결과
- user 정보 요약

---

## 13.3 사용자 API

### 내 정보 조회
`GET /api/user/me`

### 내 사용량 조회
`GET /api/user/usages?yearMonth=2026-03`

### 내 청구 내역 조회
`GET /api/user/billings?yearMonth=2026-03`

### 내 납부 내역 조회
`GET /api/user/payments`

---

## 13.4 관리자 API

### 전체 사용자 조회
`GET /api/admin/users`

### 사용자 상태 변경
`PATCH /api/admin/users/{userId}/status`

### 사용량 등록
`POST /api/admin/usages`

### 사용량 수정
`PUT /api/admin/usages/{usageId}`

### 요금 정책 등록
`POST /api/admin/policies`

### 요금 정책 목록 조회
`GET /api/admin/policies`

### 수동 정산 실행
`POST /api/admin/batch/billings`

### 전체 청구 내역 조회
`GET /api/admin/billings`

### 전체 납부 내역 조회
`GET /api/admin/payments`

### 관리자 납부 등록
`POST /api/admin/payments`

---

# 14. Spring Batch 상세 설계

## 14.1 왜 배치가 필요한가

정산은 보통 실시간으로 발생하기보다 특정 시점에 한꺼번에 처리되는 경우가 많다.  
예를 들어 월말에 모든 사용자에 대해 청구서를 생성해야 한다면 배치 처리가 적합하다.

---

## 14.2 배치가 적합한 이유

- 대량 데이터 처리 가능
- 실패 후 재실행 가능
- 작업 단계 구분 가능
- 로그 및 실행 이력 관리 가능
- 일정 시간에 자동 수행 가능

---

## 14.3 배치 작업 목표

이 프로젝트에서 배치의 목표는 다음과 같다.

1. 아직 청구되지 않은 사용량 데이터를 읽는다.
2. 각 사용자별 적용 가능한 요금 정책을 찾는다.
3. 요금을 계산한다.
4. billing 레코드를 생성한다.
5. 중복 청구를 방지한다.

---

## 14.4 배치 구성 요소

### Job
정산 전체 작업 단위

### Step
정산의 세부 단계

### Reader
사용량 데이터를 읽는다.

### Processor
요금 계산을 수행한다.

### Writer
청구 결과를 저장한다.

---

## 14.5 배치 실행 흐름

1. Job 시작
2. 처리 대상 월 확인
3. usage_history에서 대상 데이터 조회
4. 각 레코드에 대해 정책 조회
5. 금액 계산
6. billing 저장
7. 실행 결과 로그 기록
8. Job 종료

---

## 14.6 배치 재실행 시 고려 사항

배치는 같은 Job이 다시 실행될 수 있다.  
이때 가장 중요한 것은 **중복 청구 방지**다.

### 해결 방법
- user_id + year_month 조합 유니크 제약
- 배치 실행 전 존재 여부 확인
- 상태값 기반 필터링
- JobParameter로 처리 월 구분

현재 구현 메모:
- 현재 배치는 `BillingService.prepareBilling(...)` 에서 이미 청구된 건을 건너뛴다.

---

## 14.7 스케줄링

운영 환경에서는 `@Scheduled` 또는 외부 스케줄러를 통해  
매월 말 또는 매월 1일 새벽 정산을 돌릴 수 있다.

예:
- 매월 1일 02:00 정산 실행

---

# 15. 보안 설계 상세

## 15.1 인증 실패 처리

로그인 실패 시 모호한 메시지보다 적절한 표준 메시지를 제공해야 한다.

예:
- 아이디 또는 비밀번호가 올바르지 않습니다.

너무 상세하게 “아이디는 맞고 비밀번호가 틀렸다” 같은 메시지는 보안상 좋지 않다.

---

## 15.2 인가 실패 처리

권한이 없는 사용자가 관리자 API에 접근하면 `403 Forbidden`을 반환해야 한다.

---

## 15.3 비밀번호 보안

- 평문 저장 금지
- BCrypt 해시 사용
- 비밀번호 정책 적용 가능
- 비밀번호 변경 기능 확장 가능

---

## 15.4 입력값 검증

- 사용량은 음수가 될 수 없는지 검증
- yearMonth 형식 검증
- 단가/기본요금은 0 이상인지 검증
- loginId 중복 검증

---

## 15.5 SQL Injection 대응

JPA와 Prepared Statement 기반 접근을 사용하면 기본적인 보호가 가능하다.  
직접 문자열로 SQL을 조립하는 방식은 피한다.

---

## 15.6 민감 정보 노출 방지

응답 DTO에 절대 비밀번호를 포함하면 안 된다.  
또한 내부 정책 정보 중 민감한 항목은 사용자 API에서 노출하지 않도록 한다.

---

# 16. 성능 고려 사항

## 16.1 인덱스
사용량 조회와 청구 조회는 `user_id`, `year_month` 조건이 많기 때문에 복합 인덱스를 고려한다.

## 16.2 페이징
관리자 전체 사용자 목록, 전체 청구 내역은 페이지네이션이 필요하다.

## 16.3 N+1 문제
JPA 사용 시 연관관계 조회에서 N+1 문제가 생기지 않도록 Fetch Join이나 DTO 조회를 고려한다.

## 16.4 배치 Chunk Size
배치 처리 시 chunk size를 적절히 조절해야 성능과 메모리 사용량 균형을 맞출 수 있다.

---

# 17. 테스트 전략

## 17.1 단위 테스트
- 요금 계산 로직 테스트
- 정책 적용 로직 테스트
- 권한 검증 로직 테스트

## 17.2 통합 테스트
- 회원가입 → 로그인 → 조회 흐름 테스트
- 사용량 등록 → 정산 → 청구 생성 흐름 테스트
- 관리자 권한 접근 테스트

## 17.3 배치 테스트
- 특정 월 기준 배치 실행 테스트
- 중복 청구 방지 테스트
- 정책 변경 후 계산 테스트

현재 구현 메모:
- 위 세 가지와 유사한 검증이 `BillingBatchTest` 와 `BillingIntegrationTest` 로 반영되어 있다.

---

# 18. 폴더 구조 예시

```text
src/main/java/com/example/utility
 ┣ auth
 ┃ ┣ controller
 ┃ ┣ dto
 ┃ ┣ service
 ┃ ┗ domain
 ┣ user
 ┃ ┣ controller
 ┃ ┣ dto
 ┃ ┣ service
 ┃ ┗ domain
 ┣ usage
 ┃ ┣ controller
 ┃ ┣ dto
 ┃ ┣ service
 ┃ ┗ domain
 ┣ billing
 ┃ ┣ controller
 ┃ ┣ dto
 ┃ ┣ service
 ┃ ┗ domain
 ┣ payment
 ┃ ┣ controller
 ┃ ┣ dto
 ┃ ┣ service
 ┃ ┗ domain
 ┣ batch
 ┃ ┣ config
 ┃ ┣ job
 ┃ ┣ reader
 ┃ ┣ processor
 ┃ ┗ writer
 ┣ common
 ┃ ┣ config
 ┃ ┣ exception
 ┃ ┣ response
 ┃ ┗ util
 ┗ UtilityApplication.java
```

이렇게 기능별 패키지 구조로 나누면 유지보수성이 좋다.

---

# 19. 실제 동작 흐름 예시

## 19.1 회원가입
1. 사용자가 회원가입 요청
2. loginId 중복 검사
3. 비밀번호 해시 처리
4. users 테이블 저장
5. 성공 응답 반환

## 19.2 로그인
1. 사용자가 아이디/비밀번호 전송
2. Security가 사용자 조회
3. 비밀번호 검증
4. 세션 생성 또는 토큰 발급
5. 인증 성공 처리

## 19.3 사용량 등록
1. 관리자가 사용자 선택
2. 연월, 사용량 입력
3. 중복 등록 여부 확인
4. usage_history 저장

## 19.4 월말 정산
1. 배치 실행
2. 해당 월 사용량 조회
3. 정책 조회
4. 요금 계산
5. billing 저장
6. 결과 로그 기록

## 19.5 납부 처리
1. 청구 내역 확인
2. 납부 정보 등록
3. payment 저장
4. billing 상태 변경(PAID)

현재 구현 메모:
- 사용자 본인 청구가 아니면 납부를 막도록 구현되어 있다.

---

# 20. 상태값 설계

## 20.1 User 상태
- ACTIVE
- INACTIVE
- LOCKED

## 20.2 Billing 상태
- READY
- BILLED
- PAID
- OVERDUE
- CANCELED

## 20.3 Payment 상태
- PENDING
- COMPLETED
- FAILED
- REFUNDED

상태값을 명시적으로 두면 조회와 관리가 쉬워진다.

---

# 21. 확장 아이디어

## 21.1 통계 기능
- 월별 총 사용량
- 월별 총 청구 금액
- 미납 사용자 수
- 사용자 유형별 사용량 비교

## 21.2 알림 기능
- 청구서 생성 알림
- 납부 마감일 알림
- 정책 변경 안내

## 21.3 외부 연동
- 결제 API
- 문자/메일 발송 API
- IoT 계량기 데이터 수집 API

## 21.4 AI 확장
- 사용량 예측
- 이상 사용량 탐지
- 납부 위험 사용자 예측

---

# 22. 운영 관점에서의 고려 사항

## 22.1 로그 관리
- 로그인 성공/실패 로그
- 관리자 작업 로그
- 배치 실행 로그
- 예외 발생 로그

## 22.2 감사 추적
누가 언제 어떤 사용량을 등록/수정했는지 기록 가능하도록 감사 로그 테이블을 추가할 수 있다.

## 22.3 장애 대응
- 배치 실패 시 재실행 가능해야 한다.
- DB 제약조건으로 중복 생성 방지
- 관리자 수동 재처리 API 고려 가능

현재 코드베이스 기준 추가 메모:
- 애플리케이션 기본 포트는 `8080` 이라 로컬 실행 시 포트 충돌 가능성이 있다.
- 기본 설정에서는 `spring.jpa.open-in-view` 경고가 보일 수 있어 이후 운영 정리 단계에서 명시 설정 검토가 필요하다.

---

# 23. 면접에서 설명할 포인트

## 23.1 왜 이 프로젝트를 만들었는가
공공기관 업무 시스템과 유사한 구조를 경험하고 싶었기 때문이다.  
단순 게시판이 아니라 사용량, 정산, 청구, 납부 흐름이 있는 실무형 구조를 구현하고자 했다.

## 23.2 가장 중요한 기술 포인트는 무엇인가
- Spring Security 기반 인증/인가
- JPA 기반 도메인 설계
- 요금 정책 분리
- Spring Batch 기반 월말 정산 자동화
- 트랜잭션 기반 데이터 일관성 보장

## 23.3 배치를 왜 넣었는가
실무에서는 모든 데이터 처리가 실시간이 아니라 월말 정산처럼 주기적 대량 처리도 많기 때문이다.

## 23.4 어려웠던 점은 무엇인가
- 권한 분리 설계
- 중복 청구 방지
- 정책 적용 기준일 처리
- 배치 재실행 시 멱등성 보장

---

# 24. 프로젝트 구현 우선순위

## 1단계: 기본 구조
- 프로젝트 세팅
- DB 연결
- 엔티티/리포지토리 생성
- 회원가입/로그인 구현

## 2단계: 핵심 기능
- 사용량 등록/조회
- 요금 정책 등록
- 청구 내역 조회

## 3단계: 비즈니스 강화
- 요금 계산 서비스
- 납부 처리
- 관리자 기능 분리

## 4단계: 배치 자동화
- 정산 Job 구현
- 재실행 전략 적용
- 스케줄링 설정

## 5단계: 품질 강화
- 예외 처리
- 테스트 코드
- Swagger 문서화
- README 정리

---

# 25. 프로젝트의 장점 요약

이 프로젝트는 다음 이유로 포트폴리오 가치가 높다.

1. 공공기관/금융기관 느낌이 나는 업무형 프로젝트다.
2. Java + Spring + DB + SQL을 자연스럽게 보여줄 수 있다.
3. 인증/인가를 포함해 보안 설계를 설명할 수 있다.
4. 단순 CRUD를 넘어 정산 로직과 배치 자동화를 보여줄 수 있다.
5. 면접에서 구조, 흐름, 의사결정을 설명하기 좋다.

---

# 26. 한 줄 요약들

## 기술 한 줄 요약
- Spring Boot: 애플리케이션 실행 기반
- Spring Security: 인증과 권한 관리
- JPA: DB 접근 계층 단순화
- Spring Batch: 대량 정산 자동화
- RDB: 청구/납부 데이터의 일관성 보장

## 프로젝트 한 줄 요약
사용량 데이터를 기반으로 월별 요금을 계산하고, 권한을 분리해 관리하며, 배치로 정산을 자동화한 공공기관 업무형 시스템이다.

---

# 27. 최종 결론

이 프로젝트는 단순한 연습용 CRUD를 넘어서, **공공기관과 금융·정산형 실무 시스템의 핵심 구조를 압축해서 담은 백엔드 프로젝트**라고 볼 수 있다.

핵심은 다음 세 가지다.

1. **데이터 중심 구조**
   - 사용자, 사용량, 정책, 청구, 납부를 역할별로 분리했다.

2. **업무 중심 로직**
   - 사용량 등록 → 정책 적용 → 요금 계산 → 청구 생성 → 납부 확인 흐름을 구현했다.

3. **실무형 기술 요소**
   - Spring Security, JPA, RDB, 트랜잭션, 예외 처리, Spring Batch를 통해 실제 업무 시스템에 가까운 구조를 설계했다.

따라서 이 프로젝트는 공기업 전산직, 금융 전산직, 백엔드 신입 포트폴리오로 매우 적합하며,  
면접에서도 “왜 이렇게 설계했는지”를 논리적으로 설명할 수 있는 강점이 있다.

---

# 28. Next.js 프론트엔드 확장 연구

## 28.1 왜 Next.js로 가는가

현재 백엔드 MVP는 완료됐지만, 사용자는 아직 Swagger 없이 시스템을 사용할 수 없다.  
즉, 지금 프로젝트는 "API 서버"는 갖췄지만 "실제 웹사이트"는 없는 상태다.

Next.js를 선택하는 이유:
- React 기반으로 실제 웹사이트 UI를 만들 수 있다.
- App Router 기반 페이지 구조가 명확하다.
- 레이아웃, 라우팅, 데이터 로딩, 배포 구조를 한 번에 잡기 좋다.
- 현재 백엔드가 Spring Boot API 서버로 분리되어 있으므로 프론트도 별도 앱으로 두는 방식이 자연스럽다.

---

## 28.2 현재 코드베이스와의 관계

현재 백엔드는 이미 다음을 제공한다.

- 회원가입 / 로그인
- 세션 기반 인증
- 사용자 기능 API
- 관리자 기능 API
- 배치 실행 API
- Swagger/OpenAPI 문서

따라서 Next.js는 백엔드를 대체하는 것이 아니라, **기존 API를 소비하는 프론트엔드 레이어**가 된다.

구조는 다음처럼 설명할 수 있다.

`Browser -> Next.js Frontend -> Spring Boot API -> PostgreSQL`

---

## 28.3 가장 중요한 설계 포인트

### 1. 인증 방식 유지 여부
현재 백엔드는 세션 기반 인증이다.

Next.js를 붙일 때 선택지는 두 가지다.

- A. 세션 기반 유지
- B. JWT 방식으로 전환

현재 코드베이스 기준 추천은 **세션 기반 유지**다.

이유:
- 이미 백엔드가 세션 기반으로 동작한다.
- 지금 목표는 빠른 UI 구축이지 인증 구조 재설계가 아니다.
- JWT 전환은 백엔드/프론트 동시 수정 범위가 커진다.

단, 세션 기반을 유지하면 다음을 같이 고려해야 한다.

- CORS 허용
- 쿠키 전달 설정
- 프론트 요청의 `credentials: 'include'`
- 브라우저 쿠키 정책

---

## 28.4 추천 폴더 구조

현재 저장소 안에 프론트엔드를 추가한다면 아래 구조가 가장 무난하다.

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

역할:
- `app`: 페이지 라우팅
- `components`: 공통 UI 컴포넌트
- `features`: 도메인별 화면 로직
- `lib`: API 클라이언트, 쿠키 처리, 공통 fetch 유틸

---

## 28.5 초기 화면 범위

### 공통 페이지
- `/`
- `/login`
- `/signup`

### 사용자 페이지
- `/me`
- `/usages`
- `/billings`
- `/payments`

### 관리자 페이지
- `/admin`
- `/admin/users`
- `/admin/policies`
- `/admin/usages`
- `/admin/billings`
- `/admin/payments`
- `/admin/batch`

초기 MVP 프론트엔드는 "보기 좋은 완성형 사이트"보다  
"현재 백엔드 기능을 실제로 사용할 수 있게 만드는 관리형 UI"에 초점을 맞추는 것이 안전하다.

---

## 28.6 프론트엔드 데이터 흐름

예: 로그인 흐름

1. 사용자가 Next.js 로그인 페이지에서 아이디/비밀번호 입력
2. Next.js가 Spring Boot `POST /api/auth/login` 호출
3. 서버가 세션 생성
4. 브라우저가 세션 쿠키 저장
5. 이후 `GET /api/user/me` 같은 요청에 쿠키 포함

예: 관리자 배치 실행 흐름

1. 관리자가 `/admin/batch` 페이지 진입
2. 대상 연월 입력
3. Next.js가 `POST /api/admin/batch/billings` 호출
4. 응답 상태를 화면에 표시

---

## 28.7 Next.js 단계의 리스크

### 리스크 1. CORS / 쿠키 문제
백엔드와 프론트 포트가 다르면 가장 먼저 부딪히는 문제다.

### 리스크 2. 역할별 화면 분리
프론트에서 관리자 메뉴를 숨기더라도, 실제 보안은 백엔드 권한 체크가 최종 기준이다.

### 리스크 3. 상태 관리 과설계
초기에는 전역 상태 라이브러리부터 넣기보다, 페이지별 fetch + 로컬 상태로 시작하는 것이 더 안전하다.

### 리스크 4. 프론트 범위 과확장
처음부터 화려한 대시보드를 만들기보다, 로그인/조회/등록/실행이 되는 최소 UI부터 만드는 편이 좋다.

---

## 28.8 현재 시점의 추천 결론

현재 프로젝트는 **백엔드 MVP는 완료**, **프론트엔드 UI는 미구현** 상태다.

따라서 다음 작업의 가장 자연스러운 방향은:

1. 저장소 내 `frontend` 디렉터리에 Next.js 앱 추가
2. 로그인/회원가입/마이페이지/관리자 페이지 최소 UI 구현
3. 세션 기반 인증을 유지한 채 API 연동
4. 이후 필요 시 JWT 전환 또는 UI 고도화 검토

즉, 지금부터의 핵심은 새로운 백엔드 기능을 더 쌓는 것이 아니라,  
**현재 백엔드를 실제 웹사이트로 감싸는 프론트엔드 레이어를 만드는 것**이다.
