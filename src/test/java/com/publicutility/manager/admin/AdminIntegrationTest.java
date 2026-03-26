package com.publicutility.manager.admin;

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
import com.publicutility.manager.policy.repository.RatePolicyRepository;
import com.publicutility.manager.usage.repository.UsageHistoryRepository;
import com.publicutility.manager.user.domain.User;
import com.publicutility.manager.user.domain.UserRole;
import com.publicutility.manager.user.domain.UserStatus;
import com.publicutility.manager.user.dto.UserStatusUpdateRequest;
import com.publicutility.manager.user.repository.UserRepository;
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
class AdminIntegrationTest {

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
	void adminCanGetUsersAndUpdateStatus() throws Exception {
		User admin = saveUser("admin-root", "관리자", UserRole.ADMIN, UserStatus.ACTIVE);
		User target = saveUser("member-target", "대상사용자", UserRole.USER, UserStatus.ACTIVE);

		mockMvc.perform(post("/api/auth/signup")
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new SignUpRequest("member-extra", "password123", "추가유저"))))
			.andExpect(status().isOk());

		MockHttpSession adminSession = login(admin.getLoginId(), "password123");

		mockMvc.perform(get("/api/admin/users")
				.session(adminSession)
				.param("size", "10"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.content[?(@.loginId=='admin-root')]").exists())
			.andExpect(jsonPath("$.data.content[?(@.loginId=='member-target')]").exists())
			.andExpect(jsonPath("$.data.content[?(@.loginId=='member-extra')]").exists());

		mockMvc.perform(patch("/api/admin/users/{userId}/status", target.getUserId())
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new UserStatusUpdateRequest(UserStatus.LOCKED))))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.userId").value(target.getUserId()))
			.andExpect(jsonPath("$.data.status").value("LOCKED"));
	}

	@Test
	void nonAdminCannotAccessAdminUserEndpoints() throws Exception {
		saveUser("admin-for-non-admin", "관리자", UserRole.ADMIN, UserStatus.ACTIVE);
		User user = saveUser("general-user", "일반사용자", UserRole.USER, UserStatus.ACTIVE);
		MockHttpSession userSession = login(user.getLoginId(), "password123");

		mockMvc.perform(get("/api/admin/users").session(userSession))
			.andExpect(status().isForbidden());

		mockMvc.perform(patch("/api/admin/users/{userId}/status", user.getUserId())
				.session(userSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new UserStatusUpdateRequest(UserStatus.INACTIVE))))
			.andExpect(status().isForbidden());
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

	private MockHttpSession login(String loginId, String password) throws Exception {
		MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new LoginRequest(loginId, password))))
			.andExpect(status().isOk())
			.andReturn();

		return (MockHttpSession) loginResult.getRequest().getSession(false);
	}
}
