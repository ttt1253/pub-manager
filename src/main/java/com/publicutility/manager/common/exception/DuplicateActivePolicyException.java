package com.publicutility.manager.common.exception;

public class DuplicateActivePolicyException extends BusinessException {

	public DuplicateActivePolicyException() {
		super(ErrorCode.DUPLICATE_ACTIVE_POLICY);
	}
}
