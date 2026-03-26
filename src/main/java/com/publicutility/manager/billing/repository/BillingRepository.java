package com.publicutility.manager.billing.repository;

import com.publicutility.manager.billing.domain.Billing;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface BillingRepository extends JpaRepository<Billing, Long>, JpaSpecificationExecutor<Billing> {

	boolean existsByUser_UserIdAndYearMonth(Long userId, String yearMonth);

	List<Billing> findByUser_UserIdOrderByYearMonthDesc(Long userId);

	List<Billing> findAllByOrderByYearMonthDescBillingIdDesc();
}
