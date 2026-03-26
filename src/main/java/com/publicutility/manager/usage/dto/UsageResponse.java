package com.publicutility.manager.usage.dto;

import com.publicutility.manager.usage.domain.UsageHistory;
import java.math.BigDecimal;

public record UsageResponse(
	Long usageId,
	Long userId,
	String yearMonth,
	BigDecimal usageAmount
) {

	public static UsageResponse from(UsageHistory usageHistory) {
		return new UsageResponse(
			usageHistory.getUsageId(),
			usageHistory.getUser().getUserId(),
			usageHistory.getYearMonth(),
			usageHistory.getUsageAmount()
		);
	}
}
