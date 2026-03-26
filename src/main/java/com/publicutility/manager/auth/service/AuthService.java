package com.publicutility.manager.auth.service;

import com.publicutility.manager.auth.dto.AuthResponse;
import com.publicutility.manager.auth.dto.LoginRequest;
import com.publicutility.manager.auth.dto.SignUpRequest;
import com.publicutility.manager.auth.security.LoginUser;
import com.publicutility.manager.common.exception.DuplicateLoginIdException;
import com.publicutility.manager.user.domain.User;
import com.publicutility.manager.user.domain.UserRole;
import com.publicutility.manager.user.domain.UserStatus;
import com.publicutility.manager.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

	private final UserRepository userRepository;
	private final org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
	private final AuthenticationManager authenticationManager;

	@Transactional
	public AuthResponse signUp(SignUpRequest request) {
		if (userRepository.existsByLoginId(request.loginId())) {
			throw new DuplicateLoginIdException();
		}

		User user = User.builder()
			.loginId(request.loginId())
			.password(passwordEncoder.encode(request.password()))
			.name(request.name())
			.role(UserRole.USER)
			.status(UserStatus.ACTIVE)
			.build();

		return AuthResponse.from(userRepository.save(user));
	}

	@Transactional(readOnly = true)
	public Authentication authenticate(LoginRequest request) {
		Authentication authenticationToken = UsernamePasswordAuthenticationToken.unauthenticated(
			request.loginId(),
			request.password()
		);

		return authenticationManager.authenticate(authenticationToken);
	}

	@Transactional(readOnly = true)
	public AuthResponse toResponse(Authentication authentication) {
		LoginUser loginUser = (LoginUser) authentication.getPrincipal();
		return AuthResponse.from(loginUser);
	}
}
