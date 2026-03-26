package com.publicutility.manager.common.exception;

public class InvalidPolicyException extends BusinessException {

	public InvalidPolicyException() {
		super(ErrorCode.INVALID_POLICY);
	}
}
