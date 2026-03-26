package com.publicutility.manager.user.dto;

import com.publicutility.manager.user.domain.User;
import com.publicutility.manager.user.domain.UserRole;
import com.publicutility.manager.user.domain.UserStatus;
import java.time.LocalDateTime;

public record UserSummaryResponse(
	Long userId,
	String loginId,
	String name,
	UserRole role,
	UserStatus status,
	LocalDateTime createdAt
) {

	public static UserSummaryResponse from(User user) {
		return new UserSummaryResponse(
			user.getUserId(),
			user.getLoginId(),
			user.getName(),
			user.getRole(),
			user.getStatus(),
			user.getCreatedAt()
		);
	}
}
