package com.bookmyshow.config;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.boot.context.properties.source.InvalidConfigurationPropertyValueException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;

/** Stops the app before it opens the database when a private setting is missing, and names that setting. */
@Configuration
public class RequiredSettings {

    @Bean
    static BeanFactoryPostProcessor checkRequiredSettings(Environment environment) {
        return beanFactory -> {
            require(environment, "security.jwt.secret", "JWT_SECRET");
            require(environment, "spring.datasource.password", "DB_PASSWORD");
        };
    }

    private static void require(Environment environment, String property, String setting) {
        if (!StringUtils.hasText(environment.getProperty(property))) {
            throw new InvalidConfigurationPropertyValueException(property, "",
                    setting + " is not set. Copy .env.example to .env and fill it in.");
        }
    }
}
