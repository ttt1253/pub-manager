package com.publicutility.manager.payment;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.publicutility.manager.auth.dto.LoginRequest;
import com.publicutility.manager.billing.dto.BillingCreateRequest;
import com.publicutility.manager.billing.repository.BillingRepository;
import com.publicutility.manager.payment.dto.PaymentCreateRequest;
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
class PaymentIntegrationTest {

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
	void userCanPayOwnBillingAndReadOwnPayments() throws Exception {
		User admin = saveUser("payment-admin", "납부관리자", UserRole.ADMIN);
		User user = saveUser("payment-user", "납부유저", UserRole.USER);

		MockHttpSession adminSession = login(admin.getLoginId(), "password123");
		MockHttpSession userSession = login(user.getLoginId(), "password123");

		Long billingId = prepareBilling(adminSession, user.getUserId(), "2026-06", "결제정책");

		mockMvc.perform(post("/api/user/payments")
				.session(userSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(
					new PaymentCreateRequest(billingId, new BigDecimal("2500.00"), "CARD"))))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.billingId").value(billingId))
			.andExpect(jsonPath("$.data.userId").value(user.getUserId()))
			.andExpect(jsonPath("$.data.paymentStatus").value("COMPLETED"))
			.andExpect(jsonPath("$.data.paymentMethod").value("CARD"));

		mockMvc.perform(get("/api/user/payments").session(userSession))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data[0].billingId").value(billingId))
			.andExpect(jsonPath("$.data[0].paymentStatus").value("COMPLETED"));

		mockMvc.perform(get("/api/user/billings").session(userSession))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data[0].status").value("PAID"));
	}

	@Test
	void duplicatePaymentReturnsConflict() throws Exception {
		User admin = saveUser("dup-payment-admin", "중복납부관리자", UserRole.ADMIN);
		User user = saveUser("dup-payment-user", "중복납부유저", UserRole.USER);

		MockHttpSession adminSession = login(admin.getLoginId(), "password123");
		MockHttpSession userSession = login(user.getLoginId(), "password123");

		Long billingId = prepareBilling(adminSession, user.getUserId(), "2026-07", "중복납부정책");
		PaymentCreateRequest request = new PaymentCreateRequest(billingId, new BigDecimal("2500.00"), "CARD");

		mockMvc.perform(post("/api/user/payments")
				.session(userSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(request)))
			.andExpect(status().isOk());

		mockMvc.perform(post("/api/user/payments")
				.session(userSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(request)))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("PAYMENT_001"));
	}

	@Test
	void paymentAmountMustMatchBillingTotalAmount() throws Exception {
		User admin = saveUser("amount-payment-admin", "금액관리자", UserRole.ADMIN);
		User user = saveUser("amount-payment-user", "금액유저", UserRole.USER);

		MockHttpSession adminSession = login(admin.getLoginId(), "password123");
		MockHttpSession userSession = login(user.getLoginId(), "password123");

		Long billingId = prepareBilling(adminSession, user.getUserId(), "2026-09", "금액검증정책");

		mockMvc.perform(post("/api/user/payments")
				.session(userSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(
					new PaymentCreateRequest(billingId, new BigDecimal("2000.00"), "CARD"))))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("PAYMENT_002"));
	}

	@Test
	void userCannotPayAnotherUsersBilling() throws Exception {
		User admin = saveUser("owner-payment-admin", "권한관리자", UserRole.ADMIN);
		User owner = saveUser("billing-owner", "청구주인", UserRole.USER);
		User otherUser = saveUser("other-user", "다른유저", UserRole.USER);

		MockHttpSession adminSession = login(admin.getLoginId(), "password123");
		MockHttpSession otherUserSession = login(otherUser.getLoginId(), "password123");

		Long billingId = prepareBilling(adminSession, owner.getUserId(), "2026-08", "권한정책");

		mockMvc.perform(post("/api/user/payments")
				.session(otherUserSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(
					new PaymentCreateRequest(billingId, new BigDecimal("2500.00"), "CARD"))))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("AUTH_003"));
	}

	@Test
	void adminCanFilterPaymentsByUserBillingAndDateRange() throws Exception {
		User admin = saveUser("filter-payment-admin", "조회관리자", UserRole.ADMIN);
		User firstUser = saveUser("filter-payment-user-1", "첫번째납부유저", UserRole.USER);
		User secondUser = saveUser("filter-payment-user-2", "두번째납부유저", UserRole.USER);

		MockHttpSession adminSession = login(admin.getLoginId(), "password123");

		Long firstBillingId = prepareBilling(adminSession, firstUser.getUserId(), "2026-12", "조회결제정책1");
		Long secondBillingId = prepareBilling(adminSession, secondUser.getUserId(), "2027-01", "조회결제정책2");

		mockMvc.perform(post("/api/admin/payments")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(
					new PaymentCreateRequest(firstBillingId, new BigDecimal("2500.00"), "CARD"))))
			.andExpect(status().isOk());

		mockMvc.perform(post("/api/admin/payments")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(
					new PaymentCreateRequest(secondBillingId, new BigDecimal("2500.00"), "BANK"))))
			.andExpect(status().isOk());

		String today = LocalDate.now().toString();

		mockMvc.perform(get("/api/admin/payments")
				.session(adminSession)
				.param("userId", firstUser.getUserId().toString())
				.param("billingId", firstBillingId.toString())
				.param("startDate", today)
				.param("endDate", today))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalElements").value(1))
			.andExpect(jsonPath("$.data.content.length()").value(1))
			.andExpect(jsonPath("$.data.content[0].billingId").value(firstBillingId))
			.andExpect(jsonPath("$.data.content[0].userId").value(firstUser.getUserId()))
			.andExpect(jsonPath("$.data.content[0].paymentMethod").value("CARD"));

		mockMvc.perform(get("/api/admin/payments")
				.session(adminSession)
				.param("billingId", secondBillingId.toString()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.totalElements").value(1))
			.andExpect(jsonPath("$.data.content.length()").value(1))
			.andExpect(jsonPath("$.data.content[0].billingId").value(secondBillingId))
			.andExpect(jsonPath("$.data.content[0].userId").value(secondUser.getUserId()))
			.andExpect(jsonPath("$.data.content[0].paymentMethod").value("BANK"));
	}

	private User saveUser(String loginId, String name, UserRole role) {
		return userRepository.save(User.builder()
			.loginId(loginId)
			.password(passwordEncoder.encode("password123"))
			.name(name)
			.role(role)
			.status(UserStatus.ACTIVE)
			.build());
	}

	private Long prepareBilling(
		MockHttpSession adminSession,
		Long userId,
		String yearMonth,
		String policyName
	) throws Exception {
		mockMvc.perform(post("/api/admin/usages")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(
					new UsageCreateRequest(userId, yearMonth, new BigDecimal("20.00")))))
			.andExpect(status().isOk());

		mockMvc.perform(post("/api/admin/policies")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new RatePolicyCreateRequest(
					policyName,
					new BigDecimal("1000.00"),
					new BigDecimal("75.00"),
					LocalDate.parse(yearMonth + "-01"),
					true
				))))
			.andExpect(status().isOk());

		String content = mockMvc.perform(post("/api/admin/billings/manual")
				.session(adminSession)
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new BillingCreateRequest(userId, yearMonth))))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();

		return objectMapper.readTree(content).path("data").path("billingId").asLong();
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
