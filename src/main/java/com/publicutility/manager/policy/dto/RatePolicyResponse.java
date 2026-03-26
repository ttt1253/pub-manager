package com.publicutility.manager.policy.dto;

import com.publicutility.manager.policy.domain.RatePolicy;
import java.math.BigDecimal;
import java.time.LocalDate;

public record RatePolicyResponse(
	Long policyId,
	String policyName,
	BigDecimal baseRate,
	BigDecimal unitRate,
	LocalDate effectiveDate,
	boolean active
) {

	public static RatePolicyResponse from(RatePolicy ratePolicy) {
		return new RatePolicyResponse(
			ratePolicy.getPolicyId(),
			ratePolicy.getPolicyName(),
			ratePolicy.getBaseRate(),
			ratePolicy.getUnitRate(),
			ratePolicy.getEffectiveDate(),
			ratePolicy.isActive()
		);
	}
}
