package com.publicutility.manager.user.config;

import com.publicutility.manager.user.domain.User;
import com.publicutility.manager.user.domain.UserRole;
import com.publicutility.manager.user.domain.UserStatus;
import com.publicutility.manager.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class AdminDataInitializer implements ApplicationRunner {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final Environment environment;

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		String loginId = environment.getProperty("app.admin.login-id");
		String password = environment.getProperty("app.admin.password");
		String name = environment.getProperty("app.admin.name");

		if (!StringUtils.hasText(loginId) || !StringUtils.hasText(password) || !StringUtils.hasText(name)) {
			return;
		}

		if (userRepository.existsByLoginId(loginId)) {
			return;
		}

		userRepository.save(User.builder()
			.loginId(loginId)
			.password(passwordEncoder.encode(password))
			.name(name)
			.role(UserRole.ADMIN)
			.status(UserStatus.ACTIVE)
			.build());
	}
}
