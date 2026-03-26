package com.publicutility.manager.billing.controller;

import com.publicutility.manager.billing.dto.BillingCreateRequest;
import com.publicutility.manager.billing.dto.BillingResponse;
import com.publicutility.manager.billing.service.BillingService;
import com.publicutility.manager.billing.domain.BillingStatus;
import com.publicutility.manager.common.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/billings")
@RequiredArgsConstructor
public class AdminBillingController {

	private final BillingService billingService;

	@PostMapping("/manual")
	public ApiResponse<BillingResponse> createBilling(@Valid @RequestBody BillingCreateRequest request) {
		return ApiResponse.ok(billingService.createBilling(request.userId(), request.yearMonth()));
	}

	@GetMapping
	public ApiResponse<Page<BillingResponse>> getBillings(
		@RequestParam(required = false) Long userId,
		@RequestParam(required = false) String yearMonth,
		@RequestParam(required = false) BillingStatus status,
		@PageableDefault(size = 20, sort = "billedAt", direction = Sort.Direction.DESC) Pageable pageable
	) {
		return ApiResponse.ok(billingService.getAdminBillings(userId, yearMonth, status, pageable));
	}
}
