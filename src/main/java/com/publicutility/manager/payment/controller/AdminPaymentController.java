package com.publicutility.manager.payment.controller;

import com.publicutility.manager.common.response.ApiResponse;
import com.publicutility.manager.payment.dto.PaymentCreateRequest;
import com.publicutility.manager.payment.dto.PaymentResponse;
import com.publicutility.manager.payment.service.PaymentService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/payments")
@RequiredArgsConstructor
public class AdminPaymentController {

	private final PaymentService paymentService;

	@PostMapping
	public ApiResponse<PaymentResponse> pay(@Valid @RequestBody PaymentCreateRequest request) {
		return ApiResponse.ok(paymentService.pay(null, request, true));
	}

	@GetMapping
	public ApiResponse<Page<PaymentResponse>> getPayments(
		@RequestParam(required = false) Long userId,
		@RequestParam(required = false) Long billingId,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
		@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
		@PageableDefault(size = 20, sort = "paidAt", direction = Sort.Direction.DESC) Pageable pageable
	) {
		return ApiResponse.ok(paymentService.getAdminPayments(userId, billingId, startDate, endDate, pageable));
	}
}
