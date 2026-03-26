package com.publicutility.manager.policy.dto;

import jakarta.validation.constraints.NotNull;

public record RatePolicyStatusUpdateRequest(
	@NotNull(message = "active는 필수입니다.")
	Boolean active
) {
}
