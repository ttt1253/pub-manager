package com.publicutility.manager.common.exception;

public class AlreadyPaidBillingException extends BusinessException {

	public AlreadyPaidBillingException() {
		super(ErrorCode.ALREADY_PAID_BILLING);
	}
}
