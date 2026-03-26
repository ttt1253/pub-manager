package com.publicutility.manager.auth.controller;

import com.publicutility.manager.auth.dto.AuthResponse;
import com.publicutility.manager.auth.dto.LoginRequest;
import com.publicutility.manager.auth.dto.SignUpRequest;
import com.publicutility.manager.auth.service.AuthService;
import com.publicutility.manager.common.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

	private final AuthService authService;
	private final SecurityContextRepository securityContextRepository;

	@PostMapping("/signup")
	public ApiResponse<AuthResponse> signUp(@Valid @RequestBody SignUpRequest request) {
		return ApiResponse.ok(authService.signUp(request));
	}

	@PostMapping("/login")
	public ApiResponse<AuthResponse> login(
		@Valid @RequestBody LoginRequest request,
		HttpServletRequest httpServletRequest,
		HttpServletResponse httpServletResponse
	) {
		Authentication authentication = authService.authenticate(request);
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);
		securityContextRepository.saveContext(context, httpServletRequest, httpServletResponse);
		return ApiResponse.ok(authService.toResponse(authentication));
	}

	@PostMapping("/logout")
	public ApiResponse<String> logout(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		if (session != null) {
			session.invalidate();
		}
		SecurityContextHolder.clearContext();
		return ApiResponse.ok("logged out");
	}
}
