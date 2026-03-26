package com.publicutility.manager.payment.controller;

import com.publicutility.manager.auth.security.LoginUser;
import com.publicutility.manager.common.response.ApiResponse;
import com.publicutility.manager.payment.dto.PaymentCreateRequest;
import com.publicutility.manager.payment.dto.PaymentResponse;
import com.publicutility.manager.payment.service.PaymentService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user/payments")
@RequiredArgsConstructor
public class UserPaymentController {

	private final PaymentService paymentService;

	@PostMapping
	public ApiResponse<PaymentResponse> pay(
		@AuthenticationPrincipal LoginUser loginUser,
		@Valid @RequestBody PaymentCreateRequest request
	) {
		return ApiResponse.ok(paymentService.pay(loginUser.userId(), request, false));
	}

	@GetMapping
	public ApiResponse<List<PaymentResponse>> getMyPayments(@AuthenticationPrincipal LoginUser loginUser) {
		return ApiResponse.ok(paymentService.getMyPayments(loginUser.userId()));
	}
}
