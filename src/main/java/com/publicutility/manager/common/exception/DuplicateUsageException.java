package com.publicutility.manager.common.exception;

public class DuplicateUsageException extends BusinessException {

	public DuplicateUsageException() {
		super(ErrorCode.DUPLICATE_USAGE);
	}
}
