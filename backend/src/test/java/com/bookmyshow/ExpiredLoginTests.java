package com.bookmyshow;

import com.bookmyshow.support.IntegrationTest;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;

import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** An expired or broken login must not break the site (plan step 1.4). */
class ExpiredLoginTests extends IntegrationTest {

    @Value("${security.jwt.secret}") private String secret;

    private String bearer(String email, long expiresInMs) {
        return "Bearer " + Jwts.builder().setSubject(email)
                .setExpiration(new Date(System.currentTimeMillis() + expiresInMs))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret))).compact();
    }

    @Test
    void publicPagesLoadWithAnExpiredLogin() throws Exception {
        mvc.perform(get("/movies").header("Authorization", bearer(newUser(), -60_000)))
                .andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Bearer not-a-token", "Bearer "})
    void publicPagesLoadWithABrokenToken(String header) throws Exception {
        mvc.perform(get("/movies").header("Authorization", header)).andExpect(status().isOk());
    }

    @Test
    void loginWorksWithAnExpiredLogin() throws Exception {
        String email = newUser();
        mvc.perform(post("/auth/login").header("Authorization", bearer(email, -60_000))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void aWrongPasswordReturns401WithAMessage() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"wrong-password\"}".formatted(newUser())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void protectedPagesReturn401WithAnExpiredLogin() throws Exception {
        mvc.perform(get("/bookings").header("Authorization", bearer(newUser(), -60_000)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedPagesReturn401WithoutALogin() throws Exception {
        mvc.perform(get("/bookings")).andExpect(status().isUnauthorized());
    }

    @Test
    void aValidLoginStillWorks() throws Exception {
        mvc.perform(get("/bookings").header("Authorization", bearer(newUser(), 60_000)))
                .andExpect(status().isOk());
    }

    @Test
    void anOrdinaryUserStillGets403OnAdminPages() throws Exception {
        mvc.perform(post("/movies").header("Authorization", bearer(newUser(), 60_000))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }
}
