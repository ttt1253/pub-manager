package com.publicutility.manager.common.exception;

public class BillingAlreadyExistsException extends BusinessException {

	public BillingAlreadyExistsException() {
		super(ErrorCode.BILLING_ALREADY_EXISTS);
	}
}
