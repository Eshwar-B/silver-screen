package com.bookmyshow.config;

import com.bookmyshow.entity.userEntity;
import com.bookmyshow.entity.userRoleEnum;
import com.bookmyshow.repository.userRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the first admin account from ADMIN_EMAIL and ADMIN_PASSWORD. */
@Component
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final userRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public DataInitializer(userRepository userRepository, PasswordEncoder passwordEncoder,
                           @Value("${app.admin.email:}") String adminEmail,
                           @Value("${app.admin.password:}") String adminPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void createAdminAccount() {
        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            log.info("No admin account created: ADMIN_EMAIL and ADMIN_PASSWORD are not both set");
            return;
        }
        if (userRepository.findByEmail(adminEmail).isPresent()) {
            return;
        }
        userEntity user = new userEntity();
        user.setName("Admin");
        user.setEmail(adminEmail);
        user.setPassword(passwordEncoder.encode(adminPassword));
        user.setRole(userRoleEnum.ADMIN);
        user.setIsActive(true);
        userRepository.save(user);
        log.info("Admin account created");
    }
}
