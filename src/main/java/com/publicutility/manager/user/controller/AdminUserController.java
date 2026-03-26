package com.publicutility.manager.user.controller;

import com.publicutility.manager.admin.service.AdminService;
import com.publicutility.manager.common.response.ApiResponse;
import com.publicutility.manager.user.dto.UserStatusUpdateRequest;
import com.publicutility.manager.user.dto.UserSummaryResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

	private final AdminService adminService;

	@GetMapping
	public ApiResponse<Page<UserSummaryResponse>> getUsers(@PageableDefault(size = 20) Pageable pageable) {
		return ApiResponse.ok(adminService.getUsers(pageable));
	}

	@PatchMapping("/{userId}/status")
	public ApiResponse<UserSummaryResponse> updateUserStatus(
		@PathVariable Long userId,
		@Valid @RequestBody UserStatusUpdateRequest request
	) {
		return ApiResponse.ok(adminService.updateUserStatus(userId, request.status()));
	}
}
