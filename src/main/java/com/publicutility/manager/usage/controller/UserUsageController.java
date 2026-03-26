package com.publicutility.manager.usage.controller;

import com.publicutility.manager.auth.security.LoginUser;
import com.publicutility.manager.common.response.ApiResponse;
import com.publicutility.manager.usage.dto.UsageResponse;
import com.publicutility.manager.usage.service.UsageService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user/usages")
@RequiredArgsConstructor
public class UserUsageController {

	private final UsageService usageService;

	@GetMapping
	public ApiResponse<List<UsageResponse>> getMyUsages(
		@AuthenticationPrincipal LoginUser loginUser,
		@RequestParam(required = false) String yearMonth
	) {
		return ApiResponse.ok(usageService.getMyUsages(loginUser.userId(), yearMonth));
	}
}
