package com.publicutility.manager.policy.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public record RatePolicyCreateRequest(
	@NotBlank(message = "policyName은 필수입니다.")
	String policyName,

	@NotNull(message = "baseRate는 필수입니다.")
	@DecimalMin(value = "0.00", inclusive = true, message = "baseRate는 0 이상이어야 합니다.")
	BigDecimal baseRate,

	@NotNull(message = "unitRate는 필수입니다.")
	@DecimalMin(value = "0.00", inclusive = true, message = "unitRate는 0 이상이어야 합니다.")
	BigDecimal unitRate,

	@NotNull(message = "effectiveDate는 필수입니다.")
	LocalDate effectiveDate,

	@NotNull(message = "active는 필수입니다.")
	Boolean active
) {
}
