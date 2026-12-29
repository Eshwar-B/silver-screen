package com.bookmyshow.config;

import com.bookmyshow.entity.userEntity;
import com.bookmyshow.entity.userRoleEnum;
import com.bookmyshow.repository.userRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final userRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(userRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void seedDemoAdminUser() {
        String email = "admin@example.com";
        if (userRepository.findByEmail(email).isEmpty()) {
            userEntity user = new userEntity();
            user.setName("eshwar");
            user.setEmail(email);
            user.setPassword(passwordEncoder.encode("REMOVED"));
            user.setRole(userRoleEnum.ADMIN);
            user.setIsActive(true);
            userRepository.save(user);
            log.info("✅ Demo admin user created: eshwar / admin@example.com / REMOVED");
        } else {
            log.info("ℹ️ Demo user already exists, skipping.");
        }
    }
}
