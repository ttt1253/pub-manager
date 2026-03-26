package com.publicutility.manager.billing.dto;

import com.publicutility.manager.billing.domain.Billing;
import com.publicutility.manager.billing.domain.BillingStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BillingResponse(
	Long billingId,
	Long userId,
	Long policyId,
	String yearMonth,
	BigDecimal totalAmount,
	BillingStatus status,
	LocalDateTime billedAt
) {

	public static BillingResponse from(Billing billing) {
		return new BillingResponse(
			billing.getBillingId(),
			billing.getUser().getUserId(),
			billing.getPolicy().getPolicyId(),
			billing.getYearMonth(),
			billing.getTotalAmount(),
			billing.getStatus(),
			billing.getBilledAt()
		);
	}
}
