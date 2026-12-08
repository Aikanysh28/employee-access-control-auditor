package com.company.accessauditor.security.service;

import com.company.accessauditor.user.dto.CreateUserRequest;
import com.company.accessauditor.user.entity.SystemRoleName;
import com.company.accessauditor.user.service.UserService;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Creates the first administrator from environment variables when no ADMIN user exists yet.
 * Does nothing once an administrator exists, so the variables can be removed after first start.
 */
@Component
@EnableConfigurationProperties(AdminBootstrapRunner.BootstrapAdminProperties.class)
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final UserService userService;
    private final BootstrapAdminProperties properties;

    public AdminBootstrapRunner(UserService userService, BootstrapAdminProperties properties) {
        this.userService = userService;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userService.anyUserHasRole(SystemRoleName.ADMIN)) {
            return;
        }
        if (!properties.isConfigured()) {
            log.warn("No administrator exists. Set BOOTSTRAP_ADMIN_EMAIL and BOOTSTRAP_ADMIN_PASSWORD to create one.");
            return;
        }
        userService.create(new CreateUserRequest(properties.email(), properties.password(), Set.of(SystemRoleName.ADMIN)));
        log.info("Initial administrator account created");
    }

    @ConfigurationProperties(prefix = "security.bootstrap-admin")
    public record BootstrapAdminProperties(String email, String password) {

        boolean isConfigured() {
            return email != null && !email.isBlank() && password != null && !password.isBlank();
        }

        @Override
        public String toString() {
            return "BootstrapAdminProperties[email=" + email + "]";
        }
    }
}
