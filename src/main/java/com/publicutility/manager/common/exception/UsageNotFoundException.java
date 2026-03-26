package com.publicutility.manager.common.exception;

public class UsageNotFoundException extends BusinessException {

	public UsageNotFoundException() {
		super(ErrorCode.USAGE_NOT_FOUND);
	}
}
