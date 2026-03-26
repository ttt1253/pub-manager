package com.publicutility.manager.usage;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.publicutility.manager.auth.dto.LoginRequest;
import com.publicutility.manager.auth.dto.SignUpRequest;
import com.publicutility.manager.billing.dto.BillingCreateRequest;
import com.publicutility.manager.billing.repository.BillingRepository;
import com.publicutility.manager.payment.repository.PaymentRepository;
import com.publicutility.manager.policy.dto.RatePolicyCreateRequest;
import com.publicutility.manager.policy.repository.RatePolicyRepository;
import com.publicutility.manager.usage.dto.UsageCreateRequest;
import com.publicutility.manager.usage.dto.UsageUpdateRequest;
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
class UsageIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private UsageHistoryRepository usageHistoryRepository;

	@Autowired
	private BillingRepository billingRepository;

	@Autowired
	private PaymentRepository paymentRepository;

	@Autowired
	private RatePolicyRepository ratePolicyRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@BeforeEach
	void setUp() {
		paymentRepository.deleteAll();
		billingRepository.deleteAll();
		ratePolicyRepository.deleteAll();
		usageHistoryRepository.deleteAll();
		userRepository.deleteAll();
	}

	@Test
	void adminCanCreateUsageAndUserCanReadOwnUsage() throws Exception {
		User admin = userRepository.save(User.builder()
			.loginId("admin-user")
			.password(passwordEncoder.encode("password123"))
			.name("관리자")
			.role(UserRole.ADMIN)
			.status(UserStatus.ACTIVE)
			.build());

		mockMvc.perform(post("/api/auth/signup")
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new SignUpRequest("normal-user", "password123", "일반사용자"))))
			.andExpect(status().isOk());

		User normalUser = userRepository.findByLoginId("normal-user").orElseThrow();

		MockHttpSession adminSession = login("admin-user", "password123");
		MockHttpSession userSession = login("normal-user", "password123");

		mockMvc.perform(post("/api/admin/usages")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(
					new UsageCreateRequest(normalUser.getUserId(), "2026-03", new BigDecimal("120.50")))))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.userId").value(normalUser.getUserId()))
			.andExpect(jsonPath("$.data.yearMonth").value("2026-03"))
			.andExpect(jsonPath("$.data.usageAmount").value(120.50));

		mockMvc.perform(get("/api/user/usages")
				.session(userSession)
				.param("yearMonth", "2026-03"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data[0].userId").value(normalUser.getUserId()))
			.andExpect(jsonPath("$.data[0].yearMonth").value("2026-03"))
			.andExpect(jsonPath("$.data[0].usageAmount").value(120.50));
	}

	@Test
	void duplicateUsageReturnsConflict() throws Exception {
		User admin = userRepository.save(User.builder()
			.loginId("usage-admin")
			.password(passwordEncoder.encode("password123"))
			.name("관리자")
			.role(UserRole.ADMIN)
			.status(UserStatus.ACTIVE)
			.build());

		mockMvc.perform(post("/api/auth/signup")
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new SignUpRequest("usage-user", "password123", "사용자"))))
			.andExpect(status().isOk());

		User user = userRepository.findByLoginId("usage-user").orElseThrow();
		MockHttpSession adminSession = login(admin.getLoginId(), "password123");
		UsageCreateRequest request = new UsageCreateRequest(user.getUserId(), "2026-04", new BigDecimal("88.00"));

		mockMvc.perform(post("/api/admin/usages")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(request)))
			.andExpect(status().isOk());

		mockMvc.perform(post("/api/admin/usages")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(request)))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("USAGE_001"));
	}

	@Test
	void adminUsageCreateRequiresAdminRole() throws Exception {
		mockMvc.perform(post("/api/auth/signup")
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new SignUpRequest("member-user", "password123", "멤버"))))
			.andExpect(status().isOk());

		User user = userRepository.findByLoginId("member-user").orElseThrow();
		MockHttpSession userSession = login("member-user", "password123");

		mockMvc.perform(post("/api/admin/usages")
				.session(userSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(
					new UsageCreateRequest(user.getUserId(), "2026-05", new BigDecimal("77.70")))))
			.andExpect(status().isForbidden());
	}

	@Test
	void adminCanGetAndUpdateUnbilledUsage() throws Exception {
		User admin = saveUser("usage-query-admin", "관리자", UserRole.ADMIN, UserStatus.ACTIVE);
		User user = saveUser("usage-target", "대상자", UserRole.USER, UserStatus.ACTIVE);
		MockHttpSession adminSession = login(admin.getLoginId(), "password123");

		String content = mockMvc.perform(post("/api/admin/usages")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(
					new UsageCreateRequest(user.getUserId(), "2026-06", new BigDecimal("90.00")))))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();

		Long usageId = objectMapper.readTree(content).path("data").path("usageId").asLong();

		mockMvc.perform(get("/api/admin/usages")
				.session(adminSession)
				.param("userId", String.valueOf(user.getUserId()))
				.param("yearMonth", "2026-06"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data[0].usageId").value(usageId))
			.andExpect(jsonPath("$.data[0].usageAmount").value(90.00));

		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/admin/usages/{usageId}", usageId)
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new UsageUpdateRequest(new BigDecimal("95.75")))))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.usageId").value(usageId))
			.andExpect(jsonPath("$.data.usageAmount").value(95.75));

		mockMvc.perform(get("/api/user/usages")
				.session(login(user.getLoginId(), "password123"))
				.param("yearMonth", "2026-06"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data[0].usageAmount").value(95.75));
	}

	@Test
	void billedUsageCannotBeUpdated() throws Exception {
		User admin = saveUser("usage-billing-admin", "관리자", UserRole.ADMIN, UserStatus.ACTIVE);
		User user = saveUser("usage-billed-user", "청구대상", UserRole.USER, UserStatus.ACTIVE);
		MockHttpSession adminSession = login(admin.getLoginId(), "password123");

		String usageContent = mockMvc.perform(post("/api/admin/usages")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(
					new UsageCreateRequest(user.getUserId(), "2026-07", new BigDecimal("110.00")))))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();

		Long usageId = objectMapper.readTree(usageContent).path("data").path("usageId").asLong();

		mockMvc.perform(post("/api/admin/policies")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new RatePolicyCreateRequest(
					"수정금지정책",
					new BigDecimal("1000"),
					new BigDecimal("10"),
					LocalDate.of(2026, 7, 1),
					true
				))))
			.andExpect(status().isOk());

		mockMvc.perform(post("/api/admin/billings/manual")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new BillingCreateRequest(user.getUserId(), "2026-07"))))
			.andExpect(status().isOk());

		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/admin/usages/{usageId}", usageId)
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new UsageUpdateRequest(new BigDecimal("130.00")))))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("USAGE_003"));
	}

	private MockHttpSession login(String loginId, String password) throws Exception {
		MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new LoginRequest(loginId, password))))
			.andExpect(status().isOk())
			.andReturn();

		return (MockHttpSession) loginResult.getRequest().getSession(false);
	}

	private User saveUser(String loginId, String name, UserRole role, UserStatus status) {
		return userRepository.save(User.builder()
			.loginId(loginId)
			.password(passwordEncoder.encode("password123"))
			.name(name)
			.role(role)
			.status(status)
			.build());
	}
}
