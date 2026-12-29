package com.bookmyshow.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/** The page at /swagger-ui.html, where the API can be read and tried out. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI apiDescription(@Value("${server.servlet.context-path:/}") String path) {
        return new OpenAPI()
                // Without the host name, or "Try it out" would use http:// behind Render's https://
                .servers(List.of(new Server().url(path)))
                .info(new Info().title("Silver Screen API").version("1.0").description("""
                        The backend of a demo movie ticket site. Payments are simulated.

                        Movies, theatres, screens and shows can be read by anyone. For the rest, send `POST /auth/login`,
                        copy the `token` from the answer and paste it under "Authorize". Changing movies, theatres,
                        screens and shows, and the sales report, need an admin account.

                        Errors look like `{"code": "...", "message": "..."}`, with the status 400 for wrong input, 401 without a login,
                        403 for something that belongs to someone else, 404 when it does not exist, 409 when a seat or
                        show is no longer available, 429 after too many tries."""))
                .components(new Components().addSecuritySchemes("login",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("login"));
    }
}
