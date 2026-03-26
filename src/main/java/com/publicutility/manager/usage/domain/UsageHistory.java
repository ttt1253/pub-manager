package com.publicutility.manager.usage.domain;

import com.publicutility.manager.common.domain.BaseTimeEntity;
import com.publicutility.manager.user.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(
	name = "usage_history",
	uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "year_month"})
)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UsageHistory extends BaseTimeEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long usageId;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@Column(name = "year_month", nullable = false, length = 7)
	private String yearMonth;

	@Column(nullable = false, precision = 18, scale = 2)
	private BigDecimal usageAmount;

	@Builder
	private UsageHistory(User user, String yearMonth, BigDecimal usageAmount) {
		this.user = user;
		this.yearMonth = yearMonth;
		this.usageAmount = usageAmount;
	}

	public void changeUsageAmount(BigDecimal usageAmount) {
		this.usageAmount = usageAmount;
	}
}
