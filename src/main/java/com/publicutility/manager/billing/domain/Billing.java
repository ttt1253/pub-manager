package com.publicutility.manager.billing.domain;

import com.publicutility.manager.common.domain.BaseTimeEntity;
import com.publicutility.manager.policy.domain.RatePolicy;
import com.publicutility.manager.user.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(
	name = "billing",
	uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "year_month"})
)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Billing extends BaseTimeEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long billingId;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "policy_id", nullable = false)
	private RatePolicy policy;

	@Column(name = "year_month", nullable = false, length = 7)
	private String yearMonth;

	@Column(nullable = false, precision = 18, scale = 2)
	private BigDecimal totalAmount;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private BillingStatus status;

	@Column(nullable = false)
	private LocalDateTime billedAt;

	@Builder
	private Billing(
		User user,
		RatePolicy policy,
		String yearMonth,
		BigDecimal totalAmount,
		BillingStatus status,
		LocalDateTime billedAt
	) {
		this.user = user;
		this.policy = policy;
		this.yearMonth = yearMonth;
		this.totalAmount = totalAmount;
		this.status = status;
		this.billedAt = billedAt;
	}

	public boolean isPaid() {
		return status == BillingStatus.PAID;
	}

	public void markPaid() {
		this.status = BillingStatus.PAID;
	}
}
