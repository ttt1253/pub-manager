package com.publicutility.manager.usage.repository;

import com.publicutility.manager.usage.domain.UsageHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsageHistoryRepository extends JpaRepository<UsageHistory, Long> {

	boolean existsByUser_UserIdAndYearMonth(Long userId, String yearMonth);

	List<UsageHistory> findAllByOrderByYearMonthDescUsageIdDesc();

	List<UsageHistory> findByYearMonthOrderByUsageIdAsc(String yearMonth);

	List<UsageHistory> findByUser_UserIdOrderByYearMonthDescUsageIdDesc(Long userId);

	List<UsageHistory> findByUser_UserIdOrderByYearMonthDesc(Long userId);

	List<UsageHistory> findByYearMonthOrderByUsageIdDesc(String yearMonth);

	List<UsageHistory> findByUser_UserIdAndYearMonthOrderByUsageIdDesc(Long userId, String yearMonth);

	List<UsageHistory> findByUser_UserIdAndYearMonth(Long userId, String yearMonth);
}
