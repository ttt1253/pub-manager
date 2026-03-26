package com.publicutility.manager.auth.dto;

import com.publicutility.manager.auth.security.LoginUser;
import com.publicutility.manager.user.domain.User;
import com.publicutility.manager.user.domain.UserRole;

public record AuthResponse(
	Long userId,
	String loginId,
	String name,
	UserRole role
) {

	public static AuthResponse from(User user) {
		return new AuthResponse(user.getUserId(), user.getLoginId(), user.getName(), user.getRole());
	}

	public static AuthResponse from(LoginUser loginUser) {
		return new AuthResponse(loginUser.userId(), loginUser.username(), loginUser.name(), loginUser.role());
	}
}
