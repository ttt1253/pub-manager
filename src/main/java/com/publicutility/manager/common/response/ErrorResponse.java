package com.publicutility.manager.common.response;

import java.time.LocalDateTime;

public record ErrorResponse(
	LocalDateTime timestamp,
	String code,
	String message,
	String path
) {

	public static ErrorResponse of(String code, String message, String path) {
		return new ErrorResponse(LocalDateTime.now(), code, message, path);
	}
}
