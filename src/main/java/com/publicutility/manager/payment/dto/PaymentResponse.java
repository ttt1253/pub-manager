package com.publicutility.manager.payment.dto;

import com.publicutility.manager.payment.domain.Payment;
import com.publicutility.manager.payment.domain.PaymentStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentResponse(
	Long paymentId,
	Long billingId,
	Long userId,
	BigDecimal paidAmount,
	LocalDateTime paidAt,
	PaymentStatus paymentStatus,
	String paymentMethod
) {

	public static PaymentResponse from(Payment payment) {
		return new PaymentResponse(
			payment.getPaymentId(),
			payment.getBilling().getBillingId(),
			payment.getBilling().getUser().getUserId(),
			payment.getPaidAmount(),
			payment.getPaidAt(),
			payment.getPaymentStatus(),
			payment.getPaymentMethod()
		);
	}
}
