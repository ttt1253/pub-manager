package com.publicutility.manager.common.exception;

public class BillingNotFoundException extends BusinessException {

	public BillingNotFoundException() {
		super(ErrorCode.BILLING_NOT_FOUND);
	}
}
