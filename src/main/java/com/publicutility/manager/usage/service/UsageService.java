package com.publicutility.manager.usage.service;

import com.publicutility.manager.billing.repository.BillingRepository;
import com.publicutility.manager.common.exception.BilledUsageCannotBeUpdatedException;
import com.publicutility.manager.common.exception.DuplicateUsageException;
import com.publicutility.manager.common.exception.UserNotFoundException;
import com.publicutility.manager.common.exception.UsageNotFoundException;
import com.publicutility.manager.usage.domain.UsageHistory;
import com.publicutility.manager.usage.dto.UsageCreateRequest;
import com.publicutility.manager.usage.dto.UsageResponse;
import com.publicutility.manager.usage.dto.UsageUpdateRequest;
import com.publicutility.manager.usage.repository.UsageHistoryRepository;
import com.publicutility.manager.user.domain.User;
import com.publicutility.manager.user.repository.UserRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UsageService {

	private final BillingRepository billingRepository;
	private final UsageHistoryRepository usageHistoryRepository;
	private final UserRepository userRepository;

	@Transactional
	public UsageResponse createUsage(UsageCreateRequest request) {
		if (usageHistoryRepository.existsByUser_UserIdAndYearMonth(request.userId(), request.yearMonth())) {
			throw new DuplicateUsageException();
		}

		User user = userRepository.findById(request.userId())
			.orElseThrow(UserNotFoundException::new);

		UsageHistory usageHistory = UsageHistory.builder()
			.user(user)
			.yearMonth(request.yearMonth())
			.usageAmount(request.usageAmount())
			.build();

		return UsageResponse.from(usageHistoryRepository.save(usageHistory));
	}

	@Transactional(readOnly = true)
	public List<UsageResponse> getMyUsages(Long userId, String yearMonth) {
		List<UsageHistory> usageHistories = yearMonth == null || yearMonth.isBlank()
			? usageHistoryRepository.findByUser_UserIdOrderByYearMonthDesc(userId)
			: usageHistoryRepository.findByUser_UserIdAndYearMonth(userId, yearMonth);

		return usageHistories.stream()
			.map(UsageResponse::from)
			.toList();
	}

	@Transactional(readOnly = true)
	public List<UsageResponse> getAdminUsages(Long userId, String yearMonth) {
		List<UsageHistory> usageHistories;
		if (userId != null && yearMonth != null && !yearMonth.isBlank()) {
			usageHistories = usageHistoryRepository.findByUser_UserIdAndYearMonthOrderByUsageIdDesc(userId, yearMonth);
		} else if (userId != null) {
			usageHistories = usageHistoryRepository.findByUser_UserIdOrderByYearMonthDescUsageIdDesc(userId);
		} else if (yearMonth != null && !yearMonth.isBlank()) {
			usageHistories = usageHistoryRepository.findByYearMonthOrderByUsageIdDesc(yearMonth);
		} else {
			usageHistories = usageHistoryRepository.findAllByOrderByYearMonthDescUsageIdDesc();
		}

		return usageHistories.stream()
			.map(UsageResponse::from)
			.toList();
	}

	@Transactional
	public UsageResponse updateUsage(Long usageId, UsageUpdateRequest request) {
		UsageHistory usageHistory = usageHistoryRepository.findById(usageId)
			.orElseThrow(UsageNotFoundException::new);

		if (billingRepository.existsByUser_UserIdAndYearMonth(
			usageHistory.getUser().getUserId(),
			usageHistory.getYearMonth()
		)) {
			throw new BilledUsageCannotBeUpdatedException();
		}

		usageHistory.changeUsageAmount(request.usageAmount());
		return UsageResponse.from(usageHistory);
	}
}
