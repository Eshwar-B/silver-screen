package com.bookmyshow;

import com.bookmyshow.security.TryLimiter;
import com.bookmyshow.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Passwords cannot be guessed at full speed, and accounts cannot be created in bulk (plan step 2.6). */
class LoginLimitTests extends IntegrationTest {

    @Test
    void afterFiveWrongPasswordsTheAccountWaitsForThatVisitorOnly() throws Exception {
        String email = newUser();
        for (int i = 0; i < 5; i++) login("10.0.0.1", email, "wrong").andExpect(status().isUnauthorized());

        login("10.0.0.1", email, PASSWORD).andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.message", containsString("15 minutes")));
        login("10.0.0.1", email.toUpperCase(), PASSWORD).andExpect(status().isTooManyRequests());
        login("10.0.0.2", email, PASSWORD).andExpect(status().isOk());
        login("10.0.0.1", newUser(), PASSWORD).andExpect(status().isOk());
    }

    @Test
    void aCorrectPasswordStartsTheCountAgain() throws Exception {
        String email = newUser();
        for (int round = 0; round < 2; round++) {
            for (int i = 0; i < 4; i++) login("10.0.0.3", email, "wrong").andExpect(status().isUnauthorized());
            login("10.0.0.3", email, PASSWORD).andExpect(status().isOk());
        }
    }

    @Test
    void oneVisitorCannotTryManyAccounts() throws Exception {
        for (int i = 0; i < 30; i++) login("10.0.0.4", "nobody" + i + "@example.com", "wrong").andExpect(status().isUnauthorized());
        login("10.0.0.4", newUser(), PASSWORD).andExpect(status().isTooManyRequests());
    }

    @Test
    void oneVisitorCannotCreateManyAccounts() throws Exception {
        String taken = newUser();
        for (int i = 0; i < 20; i++) register("10.0.0.5", taken, "long-enough").andExpect(status().isConflict());
        register("10.0.0.5", UUID.randomUUID() + "@example.com", "long-enough").andExpect(status().isTooManyRequests());
    }

    @Test
    void aNewPasswordNeedsEightCharacters() throws Exception {
        register("10.0.0.6", UUID.randomUUID() + "@example.com", "1234567").andExpect(status().isBadRequest());
        register("10.0.0.6", UUID.randomUUID() + "@example.com", "12345678").andExpect(status().isCreated());
    }

    @Test
    void theCountEndsWithItsTimeWindow() throws Exception {
        TryLimiter limiter = new TryLimiter("");
        limiter.take("key", 1, Duration.ofMillis(200));
        assertThatThrownBy(() -> limiter.take("key", 1, Duration.ofMillis(200))).hasMessageContaining("Too many tries");
        Thread.sleep(250);
        limiter.take("key", 1, Duration.ofMillis(200));
    }

    @Test
    void theAddressComesFromTheProxyOnlyWhenThatIsSet() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.1.1.1");
        request.addHeader("CF-Connecting-IP", "203.0.113.7");
        request.addHeader("X-Forwarded-For", "1.2.3.4");
        assertThat(new TryLimiter("CF-Connecting-IP").addressOf(request)).isEqualTo("203.0.113.7");
        assertThat(new TryLimiter("").addressOf(request)).isEqualTo("10.1.1.1");
    }

    private ResultActions login(String address, String email, String password) throws Exception {
        return send(address, "/auth/login", "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password));
    }

    private ResultActions register(String address, String email, String password) throws Exception {
        return send(address, "/auth/register",
                "{\"name\":\"Test\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password));
    }

    private ResultActions send(String address, String url, String json) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json)
                .with(request -> { request.setRemoteAddr(address); return request; }));
    }
}
