package com.publicutility.manager.batch.billing;

import com.publicutility.manager.usage.domain.UsageHistory;
import com.publicutility.manager.usage.repository.UsageHistoryRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.item.support.ListItemReader;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UsageBillingReader {

	private final UsageHistoryRepository usageHistoryRepository;

	public ListItemReader<UsageHistory> reader(String yearMonth) {
		List<UsageHistory> usages = usageHistoryRepository.findByYearMonthOrderByUsageIdAsc(yearMonth);
		return new ListItemReader<>(usages);
	}
}
