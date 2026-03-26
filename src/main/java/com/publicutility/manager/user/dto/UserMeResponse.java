package com.publicutility.manager.user.dto;

import com.publicutility.manager.auth.security.LoginUser;
import com.publicutility.manager.user.domain.UserRole;

public record UserMeResponse(
	Long userId,
	String loginId,
	String name,
	UserRole role
) {

	public static UserMeResponse from(LoginUser loginUser) {
		return new UserMeResponse(
			loginUser.userId(),
			loginUser.username(),
			loginUser.name(),
			loginUser.role()
		);
	}
}
