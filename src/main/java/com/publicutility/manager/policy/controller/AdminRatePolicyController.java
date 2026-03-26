package com.publicutility.manager.policy.controller;

import com.publicutility.manager.common.response.ApiResponse;
import com.publicutility.manager.policy.dto.RatePolicyCreateRequest;
import com.publicutility.manager.policy.dto.RatePolicyResponse;
import com.publicutility.manager.policy.dto.RatePolicyStatusUpdateRequest;
import com.publicutility.manager.policy.service.RatePolicyService;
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
@RequestMapping("/api/admin/policies")
@RequiredArgsConstructor
public class AdminRatePolicyController {

	private final RatePolicyService ratePolicyService;

	@PostMapping
	public ApiResponse<RatePolicyResponse> createPolicy(@Valid @RequestBody RatePolicyCreateRequest request) {
		return ApiResponse.ok(ratePolicyService.createPolicy(request));
	}

	@GetMapping
	public ApiResponse<List<RatePolicyResponse>> getPolicies() {
		return ApiResponse.ok(ratePolicyService.getPolicies());
	}

	@GetMapping("/current")
	public ApiResponse<RatePolicyResponse> getCurrentPolicy(@RequestParam String yearMonth) {
		return ApiResponse.ok(ratePolicyService.getCurrentPolicy(yearMonth));
	}

	@PatchMapping("/{policyId}/active")
	public ApiResponse<RatePolicyResponse> updatePolicyActive(
		@PathVariable Long policyId,
		@Valid @RequestBody RatePolicyStatusUpdateRequest request
	) {
		return ApiResponse.ok(ratePolicyService.updatePolicyActive(policyId, request));
	}
}
