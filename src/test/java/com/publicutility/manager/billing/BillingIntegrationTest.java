package com.publicutility.manager.billing;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.publicutility.manager.auth.dto.LoginRequest;
import com.publicutility.manager.billing.dto.BillingCreateRequest;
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
class BillingIntegrationTest {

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
	private com.publicutility.manager.billing.repository.BillingRepository billingRepository;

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
	void adminCanCreateBillingAndUserCanReadOwnBilling() throws Exception {
		User admin = userRepository.save(User.builder()
			.loginId("billing-admin")
			.password(passwordEncoder.encode("password123"))
			.name("청구관리자")
			.role(UserRole.ADMIN)
			.status(UserStatus.ACTIVE)
			.build());

		User user = userRepository.save(User.builder()
			.loginId("billing-user")
			.password(passwordEncoder.encode("password123"))
			.name("청구사용자")
			.role(UserRole.USER)
			.status(UserStatus.ACTIVE)
			.build());

		MockHttpSession adminSession = login(admin.getLoginId(), "password123");
		MockHttpSession userSession = login(user.getLoginId(), "password123");

		mockMvc.perform(post("/api/admin/usages")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(
					new UsageCreateRequest(user.getUserId(), "2026-03", new BigDecimal("20.75")))))
			.andExpect(status().isOk());

		mockMvc.perform(post("/api/admin/policies")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new RatePolicyCreateRequest(
					"2026 정책",
					new BigDecimal("1000.00"),
					new BigDecimal("50.00"),
					LocalDate.of(2026, 1, 1),
					true
				))))
			.andExpect(status().isOk());

		mockMvc.perform(post("/api/admin/billings/manual")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new BillingCreateRequest(user.getUserId(), "2026-03"))))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.userId").value(user.getUserId()))
			.andExpect(jsonPath("$.data.yearMonth").value("2026-03"))
			.andExpect(jsonPath("$.data.totalAmount").value(2037))
			.andExpect(jsonPath("$.data.status").value("BILLED"));

		mockMvc.perform(get("/api/user/billings").session(userSession))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data[0].userId").value(user.getUserId()))
			.andExpect(jsonPath("$.data[0].totalAmount").value(2037));
	}

	@Test
	void duplicateBillingReturnsConflict() throws Exception {
		User admin = userRepository.save(User.builder()
			.loginId("dup-billing-admin")
			.password(passwordEncoder.encode("password123"))
			.name("중복청구관리자")
			.role(UserRole.ADMIN)
			.status(UserStatus.ACTIVE)
			.build());

		User user = userRepository.save(User.builder()
			.loginId("dup-billing-user")
			.password(passwordEncoder.encode("password123"))
			.name("중복청구유저")
			.role(UserRole.USER)
			.status(UserStatus.ACTIVE)
			.build());

		MockHttpSession adminSession = login(admin.getLoginId(), "password123");

		mockMvc.perform(post("/api/admin/usages")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(
					new UsageCreateRequest(user.getUserId(), "2026-04", new BigDecimal("10.00")))))
			.andExpect(status().isOk());

		mockMvc.perform(post("/api/admin/policies")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new RatePolicyCreateRequest(
					"중복청구정책",
					new BigDecimal("1000.00"),
					new BigDecimal("20.00"),
					LocalDate.of(2026, 1, 1),
					true
				))))
			.andExpect(status().isOk());

		BillingCreateRequest request = new BillingCreateRequest(user.getUserId(), "2026-04");

		mockMvc.perform(post("/api/admin/billings/manual")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(request)))
			.andExpect(status().isOk());

		mockMvc.perform(post("/api/admin/billings/manual")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(request)))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("BILLING_001"));
	}

	@Test
	void billingUsesLatestEffectivePolicyForMonth() throws Exception {
		User admin = userRepository.save(User.builder()
			.loginId("policy-billing-admin")
			.password(passwordEncoder.encode("password123"))
			.name("정책청구관리자")
			.role(UserRole.ADMIN)
			.status(UserStatus.ACTIVE)
			.build());

		User user = userRepository.save(User.builder()
			.loginId("policy-billing-user")
			.password(passwordEncoder.encode("password123"))
			.name("정책청구유저")
			.role(UserRole.USER)
			.status(UserStatus.ACTIVE)
			.build());

		MockHttpSession adminSession = login(admin.getLoginId(), "password123");

		mockMvc.perform(post("/api/admin/usages")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(
					new UsageCreateRequest(user.getUserId(), "2026-03", new BigDecimal("10.00")))))
			.andExpect(status().isOk());

		mockMvc.perform(post("/api/admin/policies")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new RatePolicyCreateRequest(
					"이전정책",
					new BigDecimal("1000.00"),
					new BigDecimal("10.00"),
					LocalDate.of(2026, 1, 1),
					true
				))))
			.andExpect(status().isOk());

		mockMvc.perform(post("/api/admin/policies")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new RatePolicyCreateRequest(
					"최신정책",
					new BigDecimal("2000.00"),
					new BigDecimal("30.00"),
					LocalDate.of(2026, 3, 1),
					true
				))))
			.andExpect(status().isOk());

		mockMvc.perform(post("/api/admin/billings/manual")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new BillingCreateRequest(user.getUserId(), "2026-03"))))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalAmount").value(2300));
	}

	@Test
	void adminCanFilterBillingsByUserYearMonthAndStatus() throws Exception {
		User admin = userRepository.save(User.builder()
			.loginId("filter-billing-admin")
			.password(passwordEncoder.encode("password123"))
			.name("조회관리자")
			.role(UserRole.ADMIN)
			.status(UserStatus.ACTIVE)
			.build());

		User firstUser = userRepository.save(User.builder()
			.loginId("filter-billing-user-1")
			.password(passwordEncoder.encode("password123"))
			.name("첫번째유저")
			.role(UserRole.USER)
			.status(UserStatus.ACTIVE)
			.build());

		User secondUser = userRepository.save(User.builder()
			.loginId("filter-billing-user-2")
			.password(passwordEncoder.encode("password123"))
			.name("두번째유저")
			.role(UserRole.USER)
			.status(UserStatus.ACTIVE)
			.build());

		MockHttpSession adminSession = login(admin.getLoginId(), "password123");

		mockMvc.perform(post("/api/admin/usages")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(
					new UsageCreateRequest(firstUser.getUserId(), "2026-10", new BigDecimal("10.00")))))
			.andExpect(status().isOk());

		mockMvc.perform(post("/api/admin/usages")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(
					new UsageCreateRequest(secondUser.getUserId(), "2026-11", new BigDecimal("15.00")))))
			.andExpect(status().isOk());

		mockMvc.perform(post("/api/admin/policies")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new RatePolicyCreateRequest(
					"조회정책",
					new BigDecimal("1000.00"),
					new BigDecimal("50.00"),
					LocalDate.of(2026, 1, 1),
					true
				))))
			.andExpect(status().isOk());

		String firstBillingContent = mockMvc.perform(post("/api/admin/billings/manual")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new BillingCreateRequest(firstUser.getUserId(), "2026-10"))))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();

		Long firstBillingId = objectMapper.readTree(firstBillingContent).path("data").path("billingId").asLong();

		mockMvc.perform(post("/api/admin/billings/manual")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new BillingCreateRequest(secondUser.getUserId(), "2026-11"))))
			.andExpect(status().isOk());

		mockMvc.perform(post("/api/admin/payments")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(
					new com.publicutility.manager.payment.dto.PaymentCreateRequest(
						firstBillingId,
						new BigDecimal("1500.00"),
						"CARD"
					))))
			.andExpect(status().isOk());

		mockMvc.perform(get("/api/admin/billings")
				.session(adminSession)
				.param("userId", firstUser.getUserId().toString())
				.param("yearMonth", "2026-10")
				.param("status", "PAID"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalElements").value(1))
			.andExpect(jsonPath("$.data.content.length()").value(1))
			.andExpect(jsonPath("$.data.content[0].userId").value(firstUser.getUserId()))
			.andExpect(jsonPath("$.data.content[0].yearMonth").value("2026-10"))
			.andExpect(jsonPath("$.data.content[0].status").value("PAID"));

		mockMvc.perform(get("/api/admin/billings")
				.session(adminSession)
				.param("status", "BILLED"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalElements").value(1))
			.andExpect(jsonPath("$.data.content.length()").value(1))
			.andExpect(jsonPath("$.data.content[0].userId").value(secondUser.getUserId()))
			.andExpect(jsonPath("$.data.content[0].yearMonth").value("2026-11"))
			.andExpect(jsonPath("$.data.content[0].status").value("BILLED"));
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
