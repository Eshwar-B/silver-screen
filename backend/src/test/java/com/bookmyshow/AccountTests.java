package com.bookmyshow;

import com.bookmyshow.entity.userEntity;
import com.bookmyshow.support.IntegrationTest;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Signing up, signing in, the profile page and ending logins (plan steps 4.2 and 6.6). */
class AccountTests extends IntegrationTest {

    private static final String NEW_PASSWORD = "another-password";

    @Autowired private ObjectMapper json;
    private String email;
    private String phone;
    private String laptop;

    @BeforeEach
    void signInTwice() throws Exception {
        email = newUser();
        phone = signIn(PASSWORD);
        laptop = signIn(PASSWORD);
    }

    @Test
    void aNewAccountIsSignedInAndIsNoAdmin() throws Exception {
        Map<String, String> form = Map.of("name", "Asha", "email", UUID.randomUUID() + "@example.com", "password", PASSWORD, "role", "ADMIN");
        String token = tokenOf(send("POST", "/auth/register", null, form).andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER")).andExpect(jsonPath("$.password").doesNotExist()));
        send("GET", "/users/me", token, null).andExpect(jsonPath("$.name").value("Asha"));
        send("POST", "/auth/register", null, form).andExpect(status().isConflict());
        send("POST", "/auth/register", null, Map.of("name", "Asha", "email", "no-email", "password", "short"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void signingOutEverywhereEndsEveryLogin() throws Exception {
        send("POST", "/users/me/sign-out-everywhere", phone, null).andExpect(status().isNoContent());
        send("GET", "/users/me", phone, null).andExpect(status().isUnauthorized());
        send("GET", "/users/me", laptop, null).andExpect(status().isUnauthorized());
        send("GET", "/users/me", signIn(PASSWORD), null).andExpect(status().isOk());
    }

    @Test
    void aNewPasswordEndsTheOtherLogins() throws Exception {
        send("PUT", "/users/me/password", phone, Map.of("currentPassword", "wrong", "newPassword", NEW_PASSWORD))
                .andExpect(status().isBadRequest());
        send("GET", "/users/me", laptop, null).andExpect(status().isOk());

        String fresh = tokenOf(send("PUT", "/users/me/password", phone, Map.of("currentPassword", PASSWORD, "newPassword", NEW_PASSWORD))
                .andExpect(status().isOk()));

        send("GET", "/users/me", fresh, null).andExpect(status().isOk());
        send("GET", "/users/me", laptop, null).andExpect(status().isUnauthorized());
        send("POST", "/auth/login", null, Map.of("email", email, "password", PASSWORD)).andExpect(status().isUnauthorized());
        assertThat(signIn(NEW_PASSWORD)).isNotBlank();
    }

    @Test
    void theCurrentPasswordCannotBeGuessed() throws Exception {
        Map<String, String> guess = Map.of("currentPassword", "wrong", "newPassword", NEW_PASSWORD);
        for (int i = 0; i < 5; i++) send("PUT", "/users/me/password", phone, guess).andExpect(status().isBadRequest());
        send("PUT", "/users/me/password", phone, guess).andExpect(status().isTooManyRequests());
    }

    @Test
    void theNameCanBeChanged() throws Exception {
        send("PUT", "/users/me", phone, Map.of("name", " Asha R ")).andExpect(jsonPath("$.name").value("Asha R"));
        send("PUT", "/users/me", phone, Map.of("name", " ")).andExpect(status().isBadRequest());
        send("PUT", "/users/me", null, Map.of("name", "Someone")).andExpect(status().isUnauthorized());
    }

    @Test
    void withoutAMailAccountTheSiteSaysSoAndStillWorks() throws Exception {
        send("GET", "/auth/features", null, null).andExpect(jsonPath("$.emails").value(false));
        send("POST", "/auth/forgot-password", null, Map.of("email", email)).andExpect(status().isServiceUnavailable());
        send("GET", "/users/me", phone, null).andExpect(jsonPath("$.emailToConfirm").value(false));
    }

    @Test
    void anAccountThatIsSwitchedOffIsSignedOut() throws Exception {
        userEntity user = users.findByEmail(email).orElseThrow();
        user.setIsActive(false);
        users.save(user);
        send("GET", "/users/me", phone, null).andExpect(status().isUnauthorized());
    }

    private String signIn(String password) throws Exception {
        return tokenOf(send("POST", "/auth/login", null, Map.of("email", email, "password", password)).andExpect(status().isOk()));
    }

    private String tokenOf(ResultActions response) throws Exception {
        return json.readTree(response.andReturn().getResponse().getContentAsString()).get("token").asString();
    }

    private ResultActions send(String method, String path, String token, Object body) throws Exception {
        var request = request(HttpMethod.valueOf(method), path);
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(request);
    }
}
