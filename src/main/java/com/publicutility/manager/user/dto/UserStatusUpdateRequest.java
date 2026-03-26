package com.publicutility.manager.user.dto;

import com.publicutility.manager.user.domain.UserStatus;
import jakarta.validation.constraints.NotNull;

public record UserStatusUpdateRequest(
	@NotNull(message = "status는 필수입니다.")
	UserStatus status
) {
}
