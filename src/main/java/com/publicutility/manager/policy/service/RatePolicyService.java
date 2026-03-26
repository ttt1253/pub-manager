package com.publicutility.manager.policy.service;

import com.publicutility.manager.common.exception.DuplicateActivePolicyException;
import com.publicutility.manager.common.exception.InvalidPolicyException;
import com.publicutility.manager.policy.domain.RatePolicy;
import com.publicutility.manager.policy.dto.RatePolicyCreateRequest;
import com.publicutility.manager.policy.dto.RatePolicyResponse;
import com.publicutility.manager.policy.dto.RatePolicyStatusUpdateRequest;
import com.publicutility.manager.policy.repository.RatePolicyRepository;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RatePolicyService {

	private final RatePolicyRepository ratePolicyRepository;

	@Transactional
	public RatePolicyResponse createPolicy(RatePolicyCreateRequest request) {
		validateDuplicateActivePolicy(null, request.effectiveDate(), request.active());

		RatePolicy ratePolicy = RatePolicy.builder()
			.policyName(request.policyName())
			.baseRate(request.baseRate())
			.unitRate(request.unitRate())
			.effectiveDate(request.effectiveDate())
			.active(request.active())
			.build();

		return RatePolicyResponse.from(ratePolicyRepository.save(ratePolicy));
	}

	@Transactional(readOnly = true)
	public List<RatePolicyResponse> getPolicies() {
		return ratePolicyRepository.findAllByOrderByEffectiveDateDescPolicyIdDesc().stream()
			.map(RatePolicyResponse::from)
			.toList();
	}

	@Transactional
	public RatePolicyResponse updatePolicyActive(Long policyId, RatePolicyStatusUpdateRequest request) {
		RatePolicy ratePolicy = ratePolicyRepository.findById(policyId)
			.orElseThrow(InvalidPolicyException::new);

		validateDuplicateActivePolicy(policyId, ratePolicy.getEffectiveDate(), request.active());
		ratePolicy.changeActive(request.active());
		return RatePolicyResponse.from(ratePolicy);
	}

	@Transactional(readOnly = true)
	public RatePolicyResponse getCurrentPolicy(String yearMonth) {
		LocalDate targetDate = LocalDate.parse(yearMonth + "-01");
		RatePolicy ratePolicy = ratePolicyRepository
			.findFirstByActiveTrueAndEffectiveDateLessThanEqualOrderByEffectiveDateDescPolicyIdDesc(targetDate)
			.orElseThrow(InvalidPolicyException::new);
		return RatePolicyResponse.from(ratePolicy);
	}

	private void validateDuplicateActivePolicy(Long policyId, LocalDate effectiveDate, boolean active) {
		if (!active) {
			return;
		}

		boolean duplicated = policyId == null
			? ratePolicyRepository.existsByActiveTrueAndEffectiveDate(effectiveDate)
			: ratePolicyRepository.existsByActiveTrueAndEffectiveDateAndPolicyIdNot(effectiveDate, policyId);

		if (duplicated) {
			throw new DuplicateActivePolicyException();
		}
	}
}
