package com.publicutility.manager.billing.controller;

import com.publicutility.manager.auth.security.LoginUser;
import com.publicutility.manager.billing.dto.BillingResponse;
import com.publicutility.manager.billing.service.BillingService;
import com.publicutility.manager.common.response.ApiResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user/billings")
@RequiredArgsConstructor
public class UserBillingController {

	private final BillingService billingService;

	@GetMapping
	public ApiResponse<List<BillingResponse>> getMyBillings(@AuthenticationPrincipal LoginUser loginUser) {
		return ApiResponse.ok(billingService.getMyBillings(loginUser.userId()));
	}
}
