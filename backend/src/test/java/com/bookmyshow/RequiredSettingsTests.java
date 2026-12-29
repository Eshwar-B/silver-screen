package com.bookmyshow;

import com.bookmyshow.config.RequiredSettings;
import com.bookmyshow.security.jwtService;
import io.jsonwebtoken.security.WeakKeyException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.source.InvalidConfigurationPropertyValueException;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The app must not start without its private settings. */
class RequiredSettingsTests {

    private static final String DB = "spring.datasource.password=some-password";
    private static final String JWT = "security.jwt.secret=some-key";

    private final ApplicationContextRunner app =
            new ApplicationContextRunner().withUserConfiguration(RequiredSettings.class);

    @Test
    void startsWhenBothAreSet() {
        app.withPropertyValues(DB, JWT).run(context -> assertThat(context).hasNotFailed());
    }

    @Test
    void refusesToStartWithoutTheDatabasePassword() {
        assertRefuses("DB_PASSWORD", JWT);
        assertRefuses("DB_PASSWORD", JWT, "spring.datasource.password=");
    }

    @Test
    void refusesToStartWithoutTheLoginKey() {
        assertRefuses("JWT_SECRET", DB);
        assertRefuses("JWT_SECRET", DB, "security.jwt.secret= ");
    }

    @Test
    void refusesALoginKeyThatIsTooShort() {
        assertThrows(WeakKeyException.class, () -> new jwtService("dG9vLXNob3J0", 1000));
    }

    private void assertRefuses(String missing, String... settings) {
        app.withPropertyValues(settings).run(context -> assertThat(context.getStartupFailure())
                .isInstanceOfSatisfying(InvalidConfigurationPropertyValueException.class,
                        failure -> assertThat(failure.getReason()).contains(missing)));
    }
}
