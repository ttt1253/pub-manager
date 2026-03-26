package com.publicutility.manager.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

	@Bean
	public OpenAPI openAPI() {
		return new OpenAPI()
			.info(new Info()
				.title("Public Utility Usage & Billing Management API")
				.description("공공 사용량·요금 관리 시스템 API 문서")
				.version("v1"))
			.addSecurityItem(new SecurityRequirement().addList("sessionAuth"))
			.schemaRequirement("sessionAuth", new SecurityScheme()
				.name("JSESSIONID")
				.type(SecurityScheme.Type.APIKEY)
				.in(SecurityScheme.In.COOKIE)
				.description("세션 기반 인증 쿠키"));
	}
}
