package com.bookmyshow.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The page at /swagger-ui.html, where the API can be read and tried out. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI apiDescription() {
        return new OpenAPI()
                .info(new Info().title("Silver Screen API").version("1.0").description("""
                        The backend of a demo movie ticket site. Payments are simulated.

                        Movies, theatres, screens and shows can be read by anyone. For the rest, send `POST /auth/login`,
                        copy the `token` from the answer and paste it under "Authorize". Changing movies, theatres,
                        screens and shows, and the sales report, need an admin account.

                        Errors look like `{"status": 409, "message": "..."}`: 400 for wrong input, 401 without a login,
                        403 for something that belongs to someone else, 404 when it does not exist, 409 when a seat or
                        show is no longer available, 429 after too many tries."""))
                .components(new Components().addSecuritySchemes("login",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("login"));
    }
}
