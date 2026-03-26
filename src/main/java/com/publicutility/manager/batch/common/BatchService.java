package com.publicutility.manager.batch.common;

import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BatchService {

	private final JobLauncher jobLauncher;
	private final Job billingJob;

	public BatchExecutionResponse runBillingJob(String yearMonth) throws Exception {
		JobParameters parameters = new JobParametersBuilder()
			.addString("yearMonth", yearMonth)
			.addLong("requestedAt", System.currentTimeMillis())
			.toJobParameters();

		JobExecution jobExecution = jobLauncher.run(billingJob, parameters);
		return new BatchExecutionResponse(
			jobExecution.getId(),
			billingJob.getName(),
			jobExecution.getStatus().name(),
			yearMonth
		);
	}
}
