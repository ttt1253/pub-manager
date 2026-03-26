package com.publicutility.manager.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.publicutility.manager.auth.dto.LoginRequest;
import com.publicutility.manager.auth.dto.SignUpRequest;
import com.publicutility.manager.user.domain.User;
import com.publicutility.manager.user.domain.UserRole;
import com.publicutility.manager.user.domain.UserStatus;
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
class AuthIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@BeforeEach
	void setUp() {
		userRepository.deleteAll();
	}

	@Test
	void signupLoginAndMeFlowWorks() throws Exception {
		SignUpRequest signUpRequest = new SignUpRequest("tester", "password123", "테스터");
		LoginRequest loginRequest = new LoginRequest("tester", "password123");

		mockMvc.perform(post("/api/auth/signup")
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(signUpRequest)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.data.loginId").value("tester"))
			.andExpect(jsonPath("$.data.role").value("USER"));

		MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(loginRequest)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.data.loginId").value("tester"))
			.andReturn();

		MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);

		mockMvc.perform(get("/api/user/me").session(session))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.data.loginId").value("tester"))
			.andExpect(jsonPath("$.data.name").value("테스터"))
			.andExpect(jsonPath("$.data.role").value("USER"));
	}

	@Test
	void duplicateLoginIdReturnsConflict() throws Exception {
		SignUpRequest request = new SignUpRequest("dup-user", "password123", "중복");

		mockMvc.perform(post("/api/auth/signup")
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(request)))
			.andExpect(status().isOk());

		mockMvc.perform(post("/api/auth/signup")
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(request)))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("AUTH_001"));
	}

	@Test
	void meRequiresAuthentication() throws Exception {
		mockMvc.perform(get("/api/user/me"))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void logoutInvalidatesSession() throws Exception {
		SignUpRequest signUpRequest = new SignUpRequest("logout-user", "password123", "로그아웃");
		mockMvc.perform(post("/api/auth/signup")
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(signUpRequest)))
			.andExpect(status().isOk());

		MockHttpSession session = login("logout-user", "password123");

		mockMvc.perform(post("/api/auth/logout").session(session))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.success").value(true))
			.andExpect(jsonPath("$.data").value("logged out"));

		mockMvc.perform(get("/api/user/me").session(session))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void inactiveUserCannotLogin() throws Exception {
		saveUser("inactive-user", "비활성", UserStatus.INACTIVE);

		mockMvc.perform(post("/api/auth/login")
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new LoginRequest("inactive-user", "password123"))))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("AUTH_004"));
	}

	@Test
	void lockedUserCannotLogin() throws Exception {
		saveUser("locked-user", "잠금", UserStatus.LOCKED);

		mockMvc.perform(post("/api/auth/login")
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new LoginRequest("locked-user", "password123"))))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("AUTH_005"));
	}

	private MockHttpSession login(String loginId, String password) throws Exception {
		MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
				.contentType("application/json")
				.content(objectMapper.writeValueAsString(new LoginRequest(loginId, password))))
			.andExpect(status().isOk())
			.andReturn();

		return (MockHttpSession) loginResult.getRequest().getSession(false);
	}

	private void saveUser(String loginId, String name, UserStatus status) {
		userRepository.save(User.builder()
			.loginId(loginId)
			.password(passwordEncoder.encode("password123"))
			.name(name)
			.role(UserRole.USER)
			.status(status)
			.build());
	}
}
