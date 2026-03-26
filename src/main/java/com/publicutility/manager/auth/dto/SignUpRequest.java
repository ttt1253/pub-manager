package com.publicutility.manager.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SignUpRequest(
	@NotBlank(message = "loginId는 필수입니다.")
	@Size(max = 50, message = "loginId는 50자 이하여야 합니다.")
	String loginId,

	@NotBlank(message = "password는 필수입니다.")
	@Size(min = 8, max = 100, message = "password는 8자 이상 100자 이하여야 합니다.")
	String password,

	@NotBlank(message = "name은 필수입니다.")
	@Size(max = 100, message = "name은 100자 이하여야 합니다.")
	String name
) {
}
