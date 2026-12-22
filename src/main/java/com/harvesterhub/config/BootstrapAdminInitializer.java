package com.harvesterhub.config;

import com.harvesterhub.entity.Role;
import com.harvesterhub.entity.User;
import com.harvesterhub.entity.enums.RoleName;
import com.harvesterhub.repository.RoleRepository;
import com.harvesterhub.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Safely provisions an initial ADMIN account ONLY when explicitly configured
 * via environment variables AND no ADMIN account exists yet.
 * Never embeds hard-coded passwords.
 */
@Component
public class BootstrapAdminInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminInitializer.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${harvesterhub.bootstrap-admin.email:}")
    private String adminEmail;

    @Value("${harvesterhub.bootstrap-admin.password:}")
    private String adminPassword;

    @Value("${harvesterhub.bootstrap-admin.name:Platform Administrator}")
    private String adminName;

    public BootstrapAdminInitializer(UserRepository userRepository,
                                     RoleRepository roleRepository,
                                     PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            return;
        }
        if (userRepository.countByRoleName(RoleName.ADMIN) > 0) {
            return;
        }
        if (adminPassword.length() < 10) {
            log.warn("Bootstrap admin password is shorter than 10 characters; skipping automatic admin provisioning.");
            return;
        }
        if (userRepository.existsByEmailIgnoreCase(adminEmail.trim())) {
            log.warn("Bootstrap admin email already exists; skipping automatic admin provisioning.");
            return;
        }
        Role adminRole = roleRepository.findByName(RoleName.ADMIN)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.ADMIN)));
        User admin = new User();
        admin.setFullName(adminName.trim());
        admin.setEmail(adminEmail.trim().toLowerCase());
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setEnabled(true);
        admin.setPreferredRole(RoleName.ADMIN.name());
        admin.getRoles().add(adminRole);
        userRepository.save(admin);
        log.info("Initial ADMIN account provisioned for email: {}", admin.getEmail());
    }
}
