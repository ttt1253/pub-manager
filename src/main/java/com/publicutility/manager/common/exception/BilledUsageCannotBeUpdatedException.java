package com.publicutility.manager.common.exception;

public class BilledUsageCannotBeUpdatedException extends BusinessException {

	public BilledUsageCannotBeUpdatedException() {
		super(ErrorCode.BILLED_USAGE_CANNOT_BE_UPDATED);
	}
}
