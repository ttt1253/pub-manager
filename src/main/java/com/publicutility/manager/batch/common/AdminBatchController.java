package com.publicutility.manager.batch.common;

import com.publicutility.manager.common.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/batch")
@RequiredArgsConstructor
public class AdminBatchController {

	private final BatchService batchService;

	@PostMapping("/billings")
	public ApiResponse<BatchExecutionResponse> runBillingBatch(@Valid @RequestBody BatchBillingRequest request) throws Exception {
		return ApiResponse.ok(batchService.runBillingJob(request.yearMonth()));
	}
}
