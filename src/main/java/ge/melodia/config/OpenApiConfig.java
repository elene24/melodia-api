/*
 * OpenApiConfig.java
 *
 * Version 2.0
 *
 * Author: Elene Margalitadze
 *
 * Copyright (c) 2026 Elene Margalitadze
 *
 * 24 December 2026
 *
 * Swagger / OpenAPI documentation settings.
 */
package ge.melodia.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Describes the API for Swagger UI and registers HTTP Basic as its
 * security scheme, so the "Authorize" button in Swagger UI can send a
 * username and password with every request.
 */
@Configuration
public class OpenApiConfig {

    public static final String BASIC_AUTH = "basicAuth";

    @Bean
    public OpenAPI melodiaOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Melodia API")
                        .version("2.0")
                        .description("Music streaming REST API. Reading the "
                                + "catalog is public. Click Authorize and "
                                + "log in (for example admin / admin123) to "
                                + "try protected endpoints."))
                .components(new Components().addSecuritySchemes(BASIC_AUTH,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("basic")))
                .addSecurityItem(new SecurityRequirement().addList(BASIC_AUTH));
    }
}
