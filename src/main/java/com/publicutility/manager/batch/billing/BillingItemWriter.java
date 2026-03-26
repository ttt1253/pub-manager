package com.publicutility.manager.batch.billing;

import com.publicutility.manager.billing.domain.Billing;
import com.publicutility.manager.billing.repository.BillingRepository;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BillingItemWriter implements ItemWriter<Billing> {

	private final BillingRepository billingRepository;

	@Override
	public void write(Chunk<? extends Billing> chunk) {
		List<Billing> items = new ArrayList<>(chunk.getItems());
		if (!items.isEmpty()) {
			billingRepository.saveAll(items);
		}
	}
}
