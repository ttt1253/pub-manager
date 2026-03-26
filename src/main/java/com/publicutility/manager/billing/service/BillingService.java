package com.publicutility.manager.billing.service;

import com.publicutility.manager.billing.domain.Billing;
import com.publicutility.manager.billing.domain.BillingStatus;
import com.publicutility.manager.billing.dto.BillingResponse;
import com.publicutility.manager.billing.repository.BillingRepository;
import com.publicutility.manager.common.exception.BillingAlreadyExistsException;
import com.publicutility.manager.common.exception.InvalidPolicyException;
import com.publicutility.manager.common.exception.UsageNotFoundException;
import com.publicutility.manager.policy.domain.RatePolicy;
import com.publicutility.manager.policy.repository.RatePolicyRepository;
import com.publicutility.manager.usage.domain.UsageHistory;
import com.publicutility.manager.usage.repository.UsageHistoryRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BillingService {

	private final BillingRepository billingRepository;
	private final UsageHistoryRepository usageHistoryRepository;
	private final RatePolicyRepository ratePolicyRepository;
	private final BillingCalculator billingCalculator;

	@Transactional
	public BillingResponse createBilling(Long userId, String yearMonth) {
		if (billingRepository.existsByUser_UserIdAndYearMonth(userId, yearMonth)) {
			throw new BillingAlreadyExistsException();
		}

		UsageHistory usageHistory = usageHistoryRepository.findByUser_UserIdAndYearMonth(userId, yearMonth).stream()
			.findFirst()
			.orElseThrow(UsageNotFoundException::new);

		Billing billing = prepareBilling(usageHistory)
			.orElseThrow(BillingAlreadyExistsException::new);

		return BillingResponse.from(billingRepository.save(billing));
	}

	@Transactional(readOnly = true)
	public Optional<Billing> prepareBilling(UsageHistory usageHistory) {
		if (billingRepository.existsByUser_UserIdAndYearMonth(usageHistory.getUser().getUserId(), usageHistory.getYearMonth())) {
			return Optional.empty();
		}

		RatePolicy ratePolicy = ratePolicyRepository
			.findFirstByActiveTrueAndEffectiveDateLessThanEqualOrderByEffectiveDateDescPolicyIdDesc(toFirstDay(usageHistory.getYearMonth()))
			.orElseThrow(InvalidPolicyException::new);

		return Optional.of(Billing.builder()
			.user(usageHistory.getUser())
			.policy(ratePolicy)
			.yearMonth(usageHistory.getYearMonth())
			.totalAmount(billingCalculator.calculate(usageHistory.getUsageAmount(), ratePolicy))
			.status(BillingStatus.BILLED)
			.billedAt(LocalDateTime.now())
			.build());
	}

	@Transactional(readOnly = true)
	public List<BillingResponse> getMyBillings(Long userId) {
		return billingRepository.findByUser_UserIdOrderByYearMonthDesc(userId).stream()
			.map(BillingResponse::from)
			.toList();
	}

	@Transactional(readOnly = true)
	public Page<BillingResponse> getAdminBillings(Long userId, String yearMonth, BillingStatus status, Pageable pageable) {
		return billingRepository.findAll((root, query, criteriaBuilder) -> {
			List<Predicate> predicates = new ArrayList<>();

			if (userId != null) {
				predicates.add(criteriaBuilder.equal(root.get("user").get("userId"), userId));
			}

			if (yearMonth != null && !yearMonth.isBlank()) {
				predicates.add(criteriaBuilder.equal(root.get("yearMonth"), yearMonth));
			}

			if (status != null) {
				predicates.add(criteriaBuilder.equal(root.get("status"), status));
			}

			return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
		}, pageable).map(BillingResponse::from);
	}

	private LocalDate toFirstDay(String yearMonth) {
		return LocalDate.parse(yearMonth + "-01");
	}
}
