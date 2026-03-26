package com.publicutility.manager.billing.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record BillingCreateRequest(
	@NotNull(message = "userId는 필수입니다.")
	Long userId,

	@NotBlank(message = "yearMonth는 필수입니다.")
	@Pattern(regexp = "^\\d{4}-(0[1-9]|1[0-2])$", message = "yearMonth는 yyyy-MM 형식이어야 합니다.")
	String yearMonth
) {
}
