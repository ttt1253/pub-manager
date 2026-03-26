package com.publicutility.manager.batch.billing;

import com.publicutility.manager.billing.domain.Billing;
import com.publicutility.manager.usage.domain.UsageHistory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.support.ListItemReader;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class BillingJobConfig {

	@Bean
	public Job billingJob(JobRepository jobRepository, Step billingStep) {
		return new JobBuilder("billingJob", jobRepository)
			.start(billingStep)
			.build();
	}

	@Bean
	public Step billingStep(
		JobRepository jobRepository,
		PlatformTransactionManager transactionManager,
		ListItemReader<UsageHistory> usageBillingItemReader,
		ItemProcessor<UsageHistory, Billing> billingItemProcessor,
		ItemWriter<Billing> billingItemWriter
	) {
		return new StepBuilder("billingStep", jobRepository)
			.<UsageHistory, Billing>chunk(100, transactionManager)
			.reader(usageBillingItemReader)
			.processor(billingItemProcessor)
			.writer(billingItemWriter)
			.build();
	}

	@Bean
	@StepScope
	public ListItemReader<UsageHistory> usageBillingItemReader(
		UsageBillingReader usageBillingReader,
		@Value("#{jobParameters['yearMonth']}") String yearMonth
	) {
		return usageBillingReader.reader(yearMonth);
	}
}
