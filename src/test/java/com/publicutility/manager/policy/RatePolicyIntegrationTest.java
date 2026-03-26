package com.publicutility.manager.policy;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.publicutility.manager.auth.dto.LoginRequest;
import com.publicutility.manager.auth.dto.SignUpRequest;
import com.publicutility.manager.billing.repository.BillingRepository;
import com.publicutility.manager.payment.repository.PaymentRepository;
import com.publicutility.manager.policy.dto.RatePolicyCreateRequest;
import com.publicutility.manager.policy.dto.RatePolicyStatusUpdateRequest;
import com.publicutility.manager.policy.repository.RatePolicyRepository;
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
class RatePolicyIntegrationTest {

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
	void adminCanCreateAndListPolicies() throws Exception {
		userRepository.save(User.builder()
			.loginId("policy-admin")
			.password(passwordEncoder.encode("password123"))
			.name("정책관리자")
			.role(UserRole.ADMIN)
			.status(UserStatus.ACTIVE)
			.build());

		MockHttpSession adminSession = login("policy-admin", "password123");

		mockMvc.perform(post("/api/admin/policies")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new RatePolicyCreateRequest(
					"2026 기본요금",
					new BigDecimal("1000.00"),
					new BigDecimal("50.00"),
					LocalDate.of(2026, 1, 1),
					true
				))))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.policyName").value("2026 기본요금"))
			.andExpect(jsonPath("$.data.baseRate").value(1000.00))
			.andExpect(jsonPath("$.data.unitRate").value(50.00))
			.andExpect(jsonPath("$.data.active").value(true));

		mockMvc.perform(get("/api/admin/policies").session(adminSession))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data[0].policyName").value("2026 기본요금"))
			.andExpect(jsonPath("$.data[0].effectiveDate").value("2026-01-01"))
			.andExpect(jsonPath("$.data[0].active").value(true));
	}

	@Test
	void policyEndpointsRequireAdminRole() throws Exception {
		mockMvc.perform(post("/api/auth/signup")
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new SignUpRequest("policy-user", "password123", "일반유저"))))
			.andExpect(status().isOk());

		MockHttpSession userSession = login("policy-user", "password123");

		mockMvc.perform(post("/api/admin/policies")
				.session(userSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new RatePolicyCreateRequest(
					"권한없음정책",
					new BigDecimal("500.00"),
					new BigDecimal("30.00"),
					LocalDate.of(2026, 2, 1),
					true
				))))
			.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/admin/policies").session(userSession))
			.andExpect(status().isForbidden());
	}

	@Test
	void duplicateActivePolicyWithSameEffectiveDateReturnsConflict() throws Exception {
		userRepository.save(User.builder()
			.loginId("policy-dup-admin")
			.password(passwordEncoder.encode("password123"))
			.name("정책중복관리자")
			.role(UserRole.ADMIN)
			.status(UserStatus.ACTIVE)
			.build());

		MockHttpSession adminSession = login("policy-dup-admin", "password123");

		mockMvc.perform(post("/api/admin/policies")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new RatePolicyCreateRequest(
					"중복정책1",
					new BigDecimal("1000.00"),
					new BigDecimal("50.00"),
					LocalDate.of(2026, 3, 1),
					true
				))))
			.andExpect(status().isOk());

		mockMvc.perform(post("/api/admin/policies")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new RatePolicyCreateRequest(
					"중복정책2",
					new BigDecimal("1500.00"),
					new BigDecimal("60.00"),
					LocalDate.of(2026, 3, 1),
					true
				))))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("POLICY_002"));
	}

	@Test
	void adminCanDeactivatePolicyAndGetCurrentPolicy() throws Exception {
		userRepository.save(User.builder()
			.loginId("policy-manage-admin")
			.password(passwordEncoder.encode("password123"))
			.name("정책관리")
			.role(UserRole.ADMIN)
			.status(UserStatus.ACTIVE)
			.build());

		MockHttpSession adminSession = login("policy-manage-admin", "password123");

		String oldPolicy = mockMvc.perform(post("/api/admin/policies")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new RatePolicyCreateRequest(
					"기존정책",
					new BigDecimal("1000.00"),
					new BigDecimal("40.00"),
					LocalDate.of(2026, 1, 1),
					true
				))))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();

		Long oldPolicyId = objectMapper.readTree(oldPolicy).path("data").path("policyId").asLong();

		mockMvc.perform(post("/api/admin/policies")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new RatePolicyCreateRequest(
					"신규정책",
					new BigDecimal("1200.00"),
					new BigDecimal("55.00"),
					LocalDate.of(2026, 4, 1),
					true
				))))
			.andExpect(status().isOk());

		mockMvc.perform(get("/api/admin/policies/current")
				.session(adminSession)
				.param("yearMonth", "2026-04"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.policyName").value("신규정책"));

		mockMvc.perform(patch("/api/admin/policies/{policyId}/active", oldPolicyId)
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new RatePolicyStatusUpdateRequest(false))))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.active").value(false));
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
