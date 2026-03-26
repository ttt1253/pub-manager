package com.publicutility.manager.payment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record PaymentCreateRequest(
	@NotNull(message = "billingId는 필수입니다.")
	Long billingId,

	@NotNull(message = "paidAmount는 필수입니다.")
	@DecimalMin(value = "0.00", inclusive = false, message = "paidAmount는 0보다 커야 합니다.")
	BigDecimal paidAmount,

	@NotBlank(message = "paymentMethod는 필수입니다.")
	String paymentMethod
) {
}
