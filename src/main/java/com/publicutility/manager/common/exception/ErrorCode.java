package com.publicutility.manager.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {

	DUPLICATE_LOGIN_ID(HttpStatus.CONFLICT, "AUTH_001", "이미 사용 중인 로그인 아이디입니다."),
	USER_NOT_FOUND(HttpStatus.NOT_FOUND, "USER_001", "사용자를 찾을 수 없습니다."),
	INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "AUTH_002", "아이디 또는 비밀번호가 올바르지 않습니다."),
	INACTIVE_USER(HttpStatus.UNAUTHORIZED, "AUTH_004", "비활성화된 계정입니다."),
	LOCKED_USER(HttpStatus.UNAUTHORIZED, "AUTH_005", "잠긴 계정입니다."),
	DUPLICATE_USAGE(HttpStatus.CONFLICT, "USAGE_001", "이미 해당 월의 사용량이 등록되어 있습니다."),
	USAGE_NOT_FOUND(HttpStatus.NOT_FOUND, "USAGE_002", "해당 월의 사용량을 찾을 수 없습니다."),
	BILLED_USAGE_CANNOT_BE_UPDATED(HttpStatus.CONFLICT, "USAGE_003", "이미 청구된 사용량은 수정할 수 없습니다."),
	INVALID_POLICY(HttpStatus.BAD_REQUEST, "POLICY_001", "적용 가능한 요금 정책을 찾을 수 없습니다."),
	DUPLICATE_ACTIVE_POLICY(HttpStatus.CONFLICT, "POLICY_002", "같은 발효일의 활성 정책은 하나만 등록할 수 있습니다."),
	BILLING_ALREADY_EXISTS(HttpStatus.CONFLICT, "BILLING_001", "이미 해당 월의 청구가 생성되어 있습니다."),
	BILLING_NOT_FOUND(HttpStatus.NOT_FOUND, "BILLING_002", "청구 정보를 찾을 수 없습니다."),
	ALREADY_PAID_BILLING(HttpStatus.CONFLICT, "PAYMENT_001", "이미 납부가 완료된 청구입니다."),
	PAYMENT_AMOUNT_MISMATCH(HttpStatus.BAD_REQUEST, "PAYMENT_002", "납부 금액은 청구 금액과 같아야 합니다."),
	UNAUTHORIZED_ACCESS(HttpStatus.FORBIDDEN, "AUTH_003", "접근 권한이 없습니다."),
	VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "COMMON_001", "요청 값이 올바르지 않습니다.");

	private final HttpStatus status;
	private final String code;
	private final String message;

	ErrorCode(HttpStatus status, String code, String message) {
		this.status = status;
		this.code = code;
		this.message = message;
	}
}
