package com.publicutility.manager.auth.security;

import com.publicutility.manager.user.domain.User;
import com.publicutility.manager.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

	private final UserRepository userRepository;

	@Override
	public UserDetails loadUserByUsername(String username) {
		User user = userRepository.findByLoginId(username)
			.orElseThrow(() -> new UsernameNotFoundException("User not found"));
		return LoginUser.from(user);
	}
}
