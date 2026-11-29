package com.newsapp.backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI newsApiOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("News App API")
                        .description("OpenAPI 3 documentation for the public news platform and authenticated newsroom management APIs.")
                        .version("1.0.0")
                        .contact(new Contact().name("News App Team")))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Paste the access token returned by POST /api/auth/login.")));
    }
}
