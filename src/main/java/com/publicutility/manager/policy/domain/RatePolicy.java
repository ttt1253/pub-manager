package com.publicutility.manager.policy.domain;

import com.publicutility.manager.common.domain.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "rate_policy")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RatePolicy extends BaseTimeEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long policyId;

	@Column(nullable = false)
	private String policyName;

	@Column(nullable = false, precision = 18, scale = 2)
	private BigDecimal baseRate;

	@Column(nullable = false, precision = 18, scale = 2)
	private BigDecimal unitRate;

	@Column(nullable = false)
	private LocalDate effectiveDate;

	@Column(nullable = false)
	private boolean active;

	@Builder
	private RatePolicy(
		String policyName,
		BigDecimal baseRate,
		BigDecimal unitRate,
		LocalDate effectiveDate,
		boolean active
	) {
		this.policyName = policyName;
		this.baseRate = baseRate;
		this.unitRate = unitRate;
		this.effectiveDate = effectiveDate;
		this.active = active;
	}

	public void changeActive(boolean active) {
		this.active = active;
	}
}
