package com.publicutility.manager.usage.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;

public record UsageCreateRequest(
	@NotNull(message = "userId는 필수입니다.")
	Long userId,

	@NotBlank(message = "yearMonth는 필수입니다.")
	@Pattern(regexp = "^\\d{4}-(0[1-9]|1[0-2])$", message = "yearMonth는 yyyy-MM 형식이어야 합니다.")
	String yearMonth,

	@NotNull(message = "usageAmount는 필수입니다.")
	@DecimalMin(value = "0.00", inclusive = false, message = "usageAmount는 0보다 커야 합니다.")
	BigDecimal usageAmount
) {
}
