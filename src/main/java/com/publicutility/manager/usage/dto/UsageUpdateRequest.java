package com.publicutility.manager.usage.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record UsageUpdateRequest(
	@NotNull(message = "usageAmount는 필수입니다.")
	@DecimalMin(value = "0.00", inclusive = false, message = "usageAmount는 0보다 커야 합니다.")
	BigDecimal usageAmount
) {
}
