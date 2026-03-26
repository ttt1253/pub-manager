package com.publicutility.manager.payment.service;

import com.publicutility.manager.billing.domain.Billing;
import com.publicutility.manager.billing.repository.BillingRepository;
import com.publicutility.manager.common.exception.AlreadyPaidBillingException;
import com.publicutility.manager.common.exception.BillingNotFoundException;
import com.publicutility.manager.common.exception.PaymentAmountMismatchException;
import com.publicutility.manager.common.exception.UnauthorizedAccessException;
import com.publicutility.manager.payment.domain.Payment;
import com.publicutility.manager.payment.domain.PaymentStatus;
import com.publicutility.manager.payment.dto.PaymentCreateRequest;
import com.publicutility.manager.payment.dto.PaymentResponse;
import com.publicutility.manager.payment.repository.PaymentRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentService {

	private final PaymentRepository paymentRepository;
	private final BillingRepository billingRepository;

	@Transactional
	public PaymentResponse pay(Long requesterUserId, PaymentCreateRequest request, boolean adminRequest) {
		Billing billing = billingRepository.findById(request.billingId())
			.orElseThrow(BillingNotFoundException::new);

		if (!adminRequest && !billing.getUser().getUserId().equals(requesterUserId)) {
			throw new UnauthorizedAccessException();
		}

		if (billing.isPaid() || paymentRepository.existsByBilling_BillingId(billing.getBillingId())) {
			throw new AlreadyPaidBillingException();
		}

		if (billing.getTotalAmount().compareTo(request.paidAmount()) != 0) {
			throw new PaymentAmountMismatchException();
		}

		Payment payment = Payment.builder()
			.billing(billing)
			.paidAmount(request.paidAmount())
			.paidAt(LocalDateTime.now())
			.paymentStatus(PaymentStatus.COMPLETED)
			.paymentMethod(request.paymentMethod())
			.build();

		billing.markPaid();

		return PaymentResponse.from(paymentRepository.save(payment));
	}

	@Transactional(readOnly = true)
	public List<PaymentResponse> getMyPayments(Long userId) {
		return paymentRepository.findByBilling_User_UserIdOrderByPaidAtDesc(userId).stream()
			.map(PaymentResponse::from)
			.toList();
	}

	@Transactional(readOnly = true)
	public Page<PaymentResponse> getAdminPayments(
		Long userId,
		Long billingId,
		LocalDate startDate,
		LocalDate endDate,
		Pageable pageable
	) {
		LocalDateTime startDateTime = startDate != null ? startDate.atStartOfDay() : null;
		LocalDateTime endDateTime = endDate != null ? endDate.plusDays(1).atStartOfDay() : null;

		return paymentRepository.findAll((root, query, criteriaBuilder) -> {
			List<Predicate> predicates = new ArrayList<>();

			if (userId != null) {
				predicates.add(criteriaBuilder.equal(root.get("billing").get("user").get("userId"), userId));
			}

			if (billingId != null) {
				predicates.add(criteriaBuilder.equal(root.get("billing").get("billingId"), billingId));
			}

			if (startDateTime != null) {
				predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("paidAt"), startDateTime));
			}

			if (endDateTime != null) {
				predicates.add(criteriaBuilder.lessThan(root.get("paidAt"), endDateTime));
			}

			return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
		}, pageable).map(PaymentResponse::from);
	}
}
