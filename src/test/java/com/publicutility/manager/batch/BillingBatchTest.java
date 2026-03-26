package com.publicutility.manager.batch;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.publicutility.manager.auth.dto.LoginRequest;
import com.publicutility.manager.batch.common.BatchBillingRequest;
import com.publicutility.manager.billing.repository.BillingRepository;
import com.publicutility.manager.payment.repository.PaymentRepository;
import com.publicutility.manager.policy.dto.RatePolicyCreateRequest;
import com.publicutility.manager.policy.repository.RatePolicyRepository;
import com.publicutility.manager.usage.dto.UsageCreateRequest;
import com.publicutility.manager.usage.repository.UsageHistoryRepository;
import com.publicutility.manager.user.domain.User;
import com.publicutility.manager.user.domain.UserRole;
import com.publicutility.manager.user.domain.UserStatus;
import com.publicutility.manager.user.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BillingBatchTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private UsageHistoryRepository usageHistoryRepository;

	@Autowired
	private RatePolicyRepository ratePolicyRepository;

	@Autowired
	private BillingRepository billingRepository;

	@Autowired
	private PaymentRepository paymentRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@BeforeEach
	void setUp() {
		paymentRepository.deleteAll();
		billingRepository.deleteAll();
		usageHistoryRepository.deleteAll();
		ratePolicyRepository.deleteAll();
		userRepository.deleteAll();
	}

	@Test
	void adminCanRunBillingBatchAndCreateBillings() throws Exception {
		User admin = saveUser("batch-admin", UserRole.ADMIN);
		User user = saveUser("batch-user", UserRole.USER);
		MockHttpSession adminSession = login(admin.getLoginId(), "password123");

		prepareUsage(adminSession, user.getUserId(), "2026-09", new BigDecimal("12.00"));
		preparePolicy(adminSession, "배치정책", new BigDecimal("1000.00"), new BigDecimal("25.00"), LocalDate.of(2026, 9, 1));

		mockMvc.perform(post("/api/admin/batch/billings")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new BatchBillingRequest("2026-09"))))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.jobName").value("billingJob"))
			.andExpect(jsonPath("$.data.status").value("COMPLETED"))
			.andExpect(jsonPath("$.data.yearMonth").value("2026-09"));

		org.assertj.core.api.Assertions.assertThat(billingRepository.findAll()).hasSize(1);
	}

	@Test
	void rerunningBillingBatchDoesNotCreateDuplicates() throws Exception {
		User admin = saveUser("batch-admin-dup", UserRole.ADMIN);
		User user = saveUser("batch-user-dup", UserRole.USER);
		MockHttpSession adminSession = login(admin.getLoginId(), "password123");

		prepareUsage(adminSession, user.getUserId(), "2026-10", new BigDecimal("8.00"));
		preparePolicy(adminSession, "배치중복정책", new BigDecimal("500.00"), new BigDecimal("20.00"), LocalDate.of(2026, 10, 1));

		BatchBillingRequest request = new BatchBillingRequest("2026-10");

		mockMvc.perform(post("/api/admin/batch/billings")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(request)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.status").value("COMPLETED"));

		mockMvc.perform(post("/api/admin/batch/billings")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(request)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.status").value("COMPLETED"));

		org.assertj.core.api.Assertions.assertThat(billingRepository.findAll()).hasSize(1);
	}

	private User saveUser(String loginId, UserRole role) {
		return userRepository.save(User.builder()
			.loginId(loginId)
			.password(passwordEncoder.encode("password123"))
			.name(loginId)
			.role(role)
			.status(UserStatus.ACTIVE)
			.build());
	}

	private void prepareUsage(MockHttpSession adminSession, Long userId, String yearMonth, BigDecimal usageAmount) throws Exception {
		mockMvc.perform(post("/api/admin/usages")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new UsageCreateRequest(userId, yearMonth, usageAmount))))
			.andExpect(status().isOk());
	}

	private void preparePolicy(
		MockHttpSession adminSession,
		String policyName,
		BigDecimal baseRate,
		BigDecimal unitRate,
		LocalDate effectiveDate
	) throws Exception {
		mockMvc.perform(post("/api/admin/policies")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(
					new RatePolicyCreateRequest(policyName, baseRate, unitRate, effectiveDate, true))))
			.andExpect(status().isOk());
	}

	private MockHttpSession login(String loginId, String password) throws Exception {
		MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new LoginRequest(loginId, password))))
			.andExpect(status().isOk())
			.andReturn();

		return (MockHttpSession) loginResult.getRequest().getSession(false);
	}
}
