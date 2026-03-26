package com.publicutility.manager.admin.service;

import com.publicutility.manager.common.exception.UserNotFoundException;
import com.publicutility.manager.user.domain.User;
import com.publicutility.manager.user.domain.UserStatus;
import com.publicutility.manager.user.dto.UserSummaryResponse;
import com.publicutility.manager.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminService {

	private final UserRepository userRepository;

	@Transactional(readOnly = true)
	public Page<UserSummaryResponse> getUsers(Pageable pageable) {
		return userRepository.findAll(pageable)
			.map(UserSummaryResponse::from);
	}

	@Transactional
	public UserSummaryResponse updateUserStatus(Long userId, UserStatus status) {
		User user = userRepository.findById(userId)
			.orElseThrow(UserNotFoundException::new);
		user.changeStatus(status);
		return UserSummaryResponse.from(user);
	}
}
