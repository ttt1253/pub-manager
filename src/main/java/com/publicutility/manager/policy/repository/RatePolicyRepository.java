package com.publicutility.manager.policy.repository;

import com.publicutility.manager.policy.domain.RatePolicy;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RatePolicyRepository extends JpaRepository<RatePolicy, Long> {

	boolean existsByActiveTrueAndEffectiveDate(LocalDate effectiveDate);

	boolean existsByActiveTrueAndEffectiveDateAndPolicyIdNot(LocalDate effectiveDate, Long policyId);

	Optional<RatePolicy> findFirstByActiveTrueAndEffectiveDateLessThanEqualOrderByEffectiveDateDescPolicyIdDesc(LocalDate date);

	List<RatePolicy> findAllByOrderByEffectiveDateDescPolicyIdDesc();
}
