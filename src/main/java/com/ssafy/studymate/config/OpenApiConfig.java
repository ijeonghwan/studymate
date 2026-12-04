package com.ssafy.studymate.config;
import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.*;
import org.springframework.context.annotation.*;

@Configuration
public class OpenApiConfig {
    @Bean OpenAPI studyMateApi() {
        return new OpenAPI().info(new Info().title("StudyMate API").version("1.0.0")
            .description("학습 기록·학습 분석·회원·커뮤니티 REST API. 먼저 GET /api/auth/csrf 실행 후 token 값을 Authorize에 입력하세요. 회원가입과 로그인 후 브라우저 세션 쿠키로 인증됩니다."))
            .components(new Components().addSecuritySchemes("csrf",new SecurityScheme().type(SecurityScheme.Type.APIKEY)
                .in(SecurityScheme.In.HEADER).name("X-CSRF-TOKEN")))
            .addSecurityItem(new SecurityRequirement().addList("csrf"));
    }
}
