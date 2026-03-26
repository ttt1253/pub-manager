package com.publicutility.manager.batch.common;

public record BatchExecutionResponse(
	Long jobExecutionId,
	String jobName,
	String status,
	String yearMonth
) {
}
