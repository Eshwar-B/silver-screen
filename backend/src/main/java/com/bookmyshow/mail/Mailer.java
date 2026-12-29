package com.bookmyshow.mail;

import com.bookmyshow.util.Masked;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Sends emails through the web API of Brevo, because Render's free plan blocks the usual mail ports.
 * Without MAIL_API_KEY and MAIL_FROM nothing is sent, and the website does not offer what needs an email.
 */
@Component
public class Mailer {

    private static final Logger log = LoggerFactory.getLogger(Mailer.class);
    private static final Duration LIMIT = Duration.ofSeconds(10);
    private static final int TRIES = 3;

    private final String apiKey;
    private final String from;
    private final Duration pause;
    private final RestClient brevo;
    /** Nobody waits for an email to be sent. Those still waiting are lost when the server stops. */
    private final ScheduledExecutorService sender = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "mail");
        thread.setDaemon(true);
        return thread;
    });

    public Mailer(@Value("${app.mail.api-key:}") String apiKey, @Value("${app.mail.from:}") String from,
                  @Value("${app.mail.url:https://api.brevo.com/v3/smtp/email}") String url,
                  @Value("${app.mail.pause:30s}") Duration pause) {
        this.apiKey = apiKey.strip();
        this.from = from.strip();
        this.pause = pause;
        JdkClientHttpRequestFactory connection =
                new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(LIMIT).build());
        connection.setReadTimeout(LIMIT);
        this.brevo = RestClient.builder().baseUrl(url).requestFactory(connection).build();
        log.info(isOn() ? "Emails are sent from {}" : "No emails are sent: MAIL_API_KEY and MAIL_FROM are not both set",
                Masked.email(this.from));
    }

    public boolean isOn() {
        return !apiKey.isEmpty() && !from.isEmpty();
    }

    public void send(String to, String subject, String text) {
        if (isOn()) sender.execute(() -> deliver(to, subject, text, 1));
    }

    private void deliver(String to, String subject, String text, int attempt) {
        try {
            brevo.post().header("api-key", apiKey).contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("sender", Map.of("name", "Silver Screen", "email", from),
                            "to", List.of(Map.of("email", to)), "subject", subject, "textContent", text))
                    .retrieve().toBodilessEntity();
            log.info("Email sent to {}", Masked.email(to));
        } catch (RuntimeException e) {
            // A refused email stays refused, such as with a wrong key. Too many at once (429) may work later.
            boolean refused = e instanceof HttpClientErrorException answer && answer.getStatusCode().value() != 429;
            // Not the message of the exception: it can contain the address
            String reason = e instanceof HttpClientErrorException answer ? answer.getStatusCode().toString() : e.getClass().getSimpleName();
            if (refused || attempt == TRIES) {
                log.error("Email to {} was not sent: {}", Masked.email(to), reason);
            } else {
                log.warn("Email to {} was not sent, trying again: {}", Masked.email(to), reason);
                sender.schedule(() -> deliver(to, subject, text, attempt + 1), pause.toMillis(), TimeUnit.MILLISECONDS);
            }
        }
    }

    @PreDestroy
    void finish() throws InterruptedException {
        sender.shutdown();
        sender.awaitTermination(LIMIT.toSeconds(), TimeUnit.SECONDS);
    }
}
