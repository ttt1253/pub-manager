package com.publicutility.manager.usage.controller;

import com.publicutility.manager.common.response.ApiResponse;
import com.publicutility.manager.usage.dto.UsageCreateRequest;
import com.publicutility.manager.usage.dto.UsageResponse;
import com.publicutility.manager.usage.dto.UsageUpdateRequest;
import com.publicutility.manager.usage.service.UsageService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/usages")
@RequiredArgsConstructor
public class AdminUsageController {

	private final UsageService usageService;

	@GetMapping
	public ApiResponse<List<UsageResponse>> getUsages(
		@RequestParam(required = false) Long userId,
		@RequestParam(required = false) String yearMonth
	) {
		return ApiResponse.ok(usageService.getAdminUsages(userId, yearMonth));
	}

	@PostMapping
	public ApiResponse<UsageResponse> createUsage(@Valid @RequestBody UsageCreateRequest request) {
		return ApiResponse.ok(usageService.createUsage(request));
	}

	@PatchMapping("/{usageId}")
	public ApiResponse<UsageResponse> updateUsage(
		@PathVariable Long usageId,
		@Valid @RequestBody UsageUpdateRequest request
	) {
		return ApiResponse.ok(usageService.updateUsage(usageId, request));
	}
}
