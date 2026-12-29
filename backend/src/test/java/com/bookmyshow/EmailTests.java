package com.bookmyshow;

import com.bookmyshow.entity.showEntity;
import com.bookmyshow.mail.Mailer;
import com.bookmyshow.security.EmailLink;
import com.bookmyshow.security.TryLimiter;
import com.bookmyshow.security.jwtService;
import com.bookmyshow.support.IntegrationTest;
import com.sun.net.httpserver.HttpServer;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.security.Key;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Emails, forgotten passwords and confirming an address (plan steps 6.3 and 6.5). Brevo is played by a small server. */
class EmailTests extends IntegrationTest {

    private record Email(String key, String to, String subject, String text) {
        String link() { return text.substring(text.indexOf('#') + 1).lines().findFirst().orElseThrow().strip(); }
    }

    private static final BlockingQueue<Email> ARRIVED = new LinkedBlockingQueue<>();
    /** What Brevo answers next; 201 when empty. */
    private static final Queue<Integer> ANSWERS = new ConcurrentLinkedQueue<>();
    private static final HttpServer BREVO = startBrevo();

    @DynamicPropertySource
    static void mailAccount(DynamicPropertyRegistry settings) {
        settings.add("app.mail.url", () -> "http://127.0.0.1:" + BREVO.getAddress().getPort() + "/v3/smtp/email");
        settings.add("app.mail.api-key", () -> "test-key");
        settings.add("app.mail.from", () -> "tickets@example.com");
        settings.add("app.mail.pause", () -> "50ms");
        settings.add("app.site-url", () -> "https://site.example.com/");
    }

    @Autowired private ObjectMapper json;
    @Autowired private Mailer mailer;
    @Autowired private jwtService jwtService;
    @Autowired private TryLimiter limiter;
    private String email;

    @BeforeEach
    void setUp() throws InterruptedException {
        ANSWERS.clear();
        // Emails of the test before may still be on their way. They arrive in order, so this one comes after them.
        mailer.send("last@example.com", "last", "text");
        while (!next().subject().equals("last")) { /* left over */ }
        limiter.forget("forgot 127.0.0.1");
        email = newUser();
    }

    @AfterAll
    static void stopBrevo() {
        BREVO.stop(0);
    }

    @Test
    void aNewAddressIsConfirmedWithTheLinkSentToIt() throws Exception {
        String address = UUID.randomUUID() + "@example.com";
        String login = tokenOf(send("POST", "/auth/register", null, Map.of("name", "Buy at evil.example", "email", address, "password", PASSWORD)));
        send("GET", "/users/me", login, null).andExpect(jsonPath("$.emailToConfirm").value(true));

        Email arrived = next();
        assertThat(arrived.to()).isEqualTo(address);
        assertThat(arrived.key()).isEqualTo("test-key");
        assertThat(arrived.text()).contains("https://site.example.com/confirm-email#").doesNotContain("evil.example");

        send("POST", "/auth/confirm-email", null, Map.of("token", arrived.link())).andExpect(status().isNoContent());
        send("GET", "/users/me", login, null).andExpect(jsonPath("$.emailToConfirm").value(false));
    }

    @Test
    void theConfirmLinkCanBeSentAgainButNotEndlessly() throws Exception {
        String login = signIn(PASSWORD);
        for (int i = 0; i < 3; i++) send("POST", "/users/me/confirm-email", login, null).andExpect(status().isAccepted());
        send("POST", "/users/me/confirm-email", login, null).andExpect(status().isTooManyRequests());
        send("POST", "/users/me/confirm-email", null, null).andExpect(status().isUnauthorized());
        send("POST", "/auth/confirm-email", null, Map.of("token", next().link())).andExpect(status().isNoContent());
    }

    @Test
    void aForgottenPasswordIsReplacedOnce() throws Exception {
        String oldLogin = signIn(PASSWORD);
        send("POST", "/auth/forgot-password", null, Map.of("email", email)).andExpect(status().isAccepted());
        Email arrived = next();
        assertThat(arrived.text()).contains("https://site.example.com/reset-password#");

        Map<String, String> form = Map.of("token", arrived.link(), "newPassword", "another-password");
        send("POST", "/auth/reset-password", null, Map.of("token", arrived.link(), "newPassword", "short")).andExpect(status().isBadRequest());
        String login = tokenOf(send("POST", "/auth/reset-password", null, form).andExpect(status().isOk()));

        send("GET", "/users/me", login, null).andExpect(status().isOk()).andExpect(jsonPath("$.emailToConfirm").value(false));
        send("GET", "/users/me", oldLogin, null).andExpect(status().isUnauthorized());
        send("POST", "/auth/login", null, Map.of("email", email, "password", PASSWORD)).andExpect(status().isUnauthorized());
        assertThat(signIn("another-password")).isNotBlank();
        assertThat(next().subject()).isEqualTo("Your password was changed");
        send("POST", "/auth/reset-password", null, form).andExpect(status().isBadRequest());
    }

    @Test
    void nobodyCanFindOutWhoHasAnAccount() throws Exception {
        String stranger = UUID.randomUUID() + "@example.com";
        String known = send("POST", "/auth/forgot-password", null, Map.of("email", email)).andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        String unknown = send("POST", "/auth/forgot-password", null, Map.of("email", stranger)).andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        assertThat(unknown).isEqualTo(known);
        assertThat(next().to()).isEqualTo(email);
        nothingMoreArrived();
    }

    @Test
    void askingForLinksIsLimited() throws Exception {
        for (int i = 0; i < 3; i++) send("POST", "/auth/forgot-password", null, Map.of("email", email)).andExpect(status().isAccepted());
        send("POST", "/auth/forgot-password", null, Map.of("email", email)).andExpect(status().isTooManyRequests());
    }

    @Test
    void aLinkOnlyWorksForWhatItWasMadeFor() throws Exception {
        var user = users.findByEmail(email).orElseThrow();
        String confirm = jwtService.generateLink(user, EmailLink.CONFIRM_EMAIL);
        String reset = jwtService.generateLink(user, EmailLink.RESET_PASSWORD);
        String login = signIn(PASSWORD);

        for (String wrong : new String[]{confirm, login, "nonsense", expired(user.getId()), reset.substring(0, reset.length() - 3) + "abc"}) {
            send("POST", "/auth/reset-password", null, Map.of("token", wrong, "newPassword", "another-password")).andExpect(status().isBadRequest());
        }
        send("POST", "/auth/confirm-email", null, Map.of("token", reset)).andExpect(status().isBadRequest());
        send("GET", "/users/me", reset, null).andExpect(status().isUnauthorized());
        send("GET", "/users/me", confirm, null).andExpect(status().isUnauthorized());

        user.setIsActive(false);
        users.save(user);
        send("POST", "/auth/reset-password", null, Map.of("token", reset, "newPassword", "another-password")).andExpect(status().isBadRequest());
    }

    @Test
    void ticketsAndRefundsGoToConfirmedAddressesOnly() throws Exception {
        showEntity show = newShow(LocalDateTime.of(2030, 1, 5, 18, 30));
        Long seat = firstSeat(show);
        Long unconfirmed = book(email, show.getId(), seat);
        pay(email, unconfirmed);
        bookingService.cancelBooking(email, unconfirmed);
        nothingMoreArrived();

        confirm(email);
        Long unpaid = book(email, show.getId(), seat);
        bookingService.cancelBooking(email, unpaid);
        nothingMoreArrived();

        Long booking = book(email, show.getId(), seat);
        pay(email, booking);
        Email ticket = next();
        assertThat(ticket.to()).isEqualTo(email);
        assertThat(ticket.subject()).isEqualTo("Your ticket for Test Movie");
        assertThat(ticket.text()).contains("Hi Test User", "Test Theatre, Screen 1", "Saturday 5 January 2030, 6:30", "Seats: A1", "Paid: ₹",
                "https://site.example.com/bookings/" + booking, "student project");

        bookingService.cancelBooking(email, booking);
        assertThat(next().text()).contains("is cancelled", "goes back the way you paid");
    }

    @Test
    void aBusyMailServiceIsAskedAgainAndARefusalIsNot() throws Exception {
        ANSWERS.addAll(java.util.List.of(503, 429));
        mailer.send(email, "third time lucky", "text");
        for (int i = 0; i < 3; i++) assertThat(next().subject()).isEqualTo("third time lucky");

        ANSWERS.add(401);
        mailer.send(email, "refused", "text");
        assertThat(next().subject()).isEqualTo("refused");
        Thread.sleep(200); // longer than the pause before another try
        nothingMoreArrived();
    }

    private void confirm(String address) {
        var user = users.findByEmail(address).orElseThrow();
        user.setEmailConfirmed(true);
        users.save(user);
    }

    private String expired(Long userId) {
        return Jwts.builder().setClaims(Map.of("kind", "RESET_PASSWORD", "version", 0)).setSubject(userId.toString())
                .setExpiration(Date.from(Instant.now().minusSeconds(1)))
                .signWith((Key) ReflectionTestUtils.getField(jwtService, "linkKey")).compact();
    }

    private static Email next() throws InterruptedException {
        Email email = ARRIVED.poll(5, TimeUnit.SECONDS);
        assertThat(email).as("an email").isNotNull();
        return email;
    }

    /** Emails arrive in order, so when this one is next, there was no other. */
    private void nothingMoreArrived() throws InterruptedException {
        mailer.send("last@example.com", "last", "text");
        assertThat(next().subject()).isEqualTo("last");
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

    private static HttpServer startBrevo() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            server.createContext("/v3/smtp/email", exchange -> {
                JsonNode body = new ObjectMapper().readTree(exchange.getRequestBody());
                ARRIVED.add(new Email(exchange.getRequestHeaders().getFirst("api-key"), body.at("/to/0/email").asString(),
                        body.get("subject").asString(), body.get("textContent").asString()));
                Integer answer = ANSWERS.poll();
                exchange.sendResponseHeaders(answer == null ? 201 : answer, -1);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
