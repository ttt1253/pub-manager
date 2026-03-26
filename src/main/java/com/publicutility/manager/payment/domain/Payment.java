package com.publicutility.manager.payment.domain;

import com.publicutility.manager.billing.domain.Billing;
import com.publicutility.manager.common.domain.BaseTimeEntity;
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
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "payment")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment extends BaseTimeEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long paymentId;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "billing_id", nullable = false)
	private Billing billing;

	@Column(nullable = false, precision = 18, scale = 2)
	private BigDecimal paidAmount;

	@Column(nullable = false)
	private LocalDateTime paidAt;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private PaymentStatus paymentStatus;

	@Column(length = 50)
	private String paymentMethod;

	@Builder
	private Payment(
		Billing billing,
		BigDecimal paidAmount,
		LocalDateTime paidAt,
		PaymentStatus paymentStatus,
		String paymentMethod
	) {
		this.billing = billing;
		this.paidAmount = paidAmount;
		this.paidAt = paidAt;
		this.paymentStatus = paymentStatus;
		this.paymentMethod = paymentMethod;
	}
}
