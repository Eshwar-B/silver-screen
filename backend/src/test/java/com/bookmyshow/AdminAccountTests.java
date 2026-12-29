package com.bookmyshow;

import com.bookmyshow.config.DataInitializer;
import com.bookmyshow.entity.userEntity;
import com.bookmyshow.entity.userRoleEnum;
import com.bookmyshow.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The first admin account comes from private settings, never from the code. */
class AdminAccountTests extends IntegrationTest {

    @Test
    void createsTheAdminOnceFromTheSettings() {
        String email = "admin.settings@example.com";
        long before = users.count();

        new DataInitializer(users, passwordEncoder, email, PASSWORD).createAdminAccount();
        new DataInitializer(users, passwordEncoder, email, "another-password").createAdminAccount();

        userEntity admin = users.findByEmail(email).orElseThrow();
        assertEquals(before + 1, users.count());
        assertEquals(userRoleEnum.ADMIN, admin.getRole());
        assertTrue(passwordEncoder.matches(PASSWORD, admin.getPassword()));
    }

    @Test
    void createsNoAdminWhenEitherSettingIsMissing() {
        long before = users.count();
        new DataInitializer(users, passwordEncoder, "", PASSWORD).createAdminAccount();
        new DataInitializer(users, passwordEncoder, "admin.no.password@example.com", " ").createAdminAccount();
        assertEquals(before, users.count());
    }
}
