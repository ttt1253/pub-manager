package com.publicutility.manager.billing.service;

import com.publicutility.manager.policy.domain.RatePolicy;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Component;

@Component
public class BillingCalculator {

	public BigDecimal calculate(BigDecimal usageAmount, RatePolicy policy) {
		BigDecimal rawAmount = policy.getBaseRate()
			.add(usageAmount.multiply(policy.getUnitRate()));
		return rawAmount.setScale(0, RoundingMode.DOWN);
	}
}
