package com.publicutility.manager.batch.billing;

import com.publicutility.manager.billing.domain.Billing;
import com.publicutility.manager.billing.service.BillingService;
import com.publicutility.manager.usage.domain.UsageHistory;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BillingItemProcessor implements ItemProcessor<UsageHistory, Billing> {

	private final BillingService billingService;

	@Override
	public Billing process(UsageHistory item) {
		Optional<Billing> billing = billingService.prepareBilling(item);
		return billing.orElse(null);
	}
}
