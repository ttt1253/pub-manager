package com.publicutility.manager.common.exception;

public class DuplicateLoginIdException extends BusinessException {

	public DuplicateLoginIdException() {
		super(ErrorCode.DUPLICATE_LOGIN_ID);
	}
}
