package com.publicutility.manager.common.exception;

public class UnauthorizedAccessException extends BusinessException {

	public UnauthorizedAccessException() {
		super(ErrorCode.UNAUTHORIZED_ACCESS);
	}
}
