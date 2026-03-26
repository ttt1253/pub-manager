package com.publicutility.manager.payment.repository;

import com.publicutility.manager.payment.domain.Payment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface PaymentRepository extends JpaRepository<Payment, Long>, JpaSpecificationExecutor<Payment> {

	boolean existsByBilling_BillingId(Long billingId);

	List<Payment> findByBilling_User_UserIdOrderByPaidAtDesc(Long userId);

	List<Payment> findAllByOrderByPaidAtDescPaymentIdDesc();
}
