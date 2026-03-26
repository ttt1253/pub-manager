package com.publicutility.manager.user.controller;

import com.publicutility.manager.auth.security.LoginUser;
import com.publicutility.manager.common.response.ApiResponse;
import com.publicutility.manager.user.dto.UserMeResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
public class UserController {

	@GetMapping("/me")
	public ApiResponse<UserMeResponse> me(@AuthenticationPrincipal LoginUser loginUser) {
		return ApiResponse.ok(UserMeResponse.from(loginUser));
	}
}
