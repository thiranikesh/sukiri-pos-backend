package lk.acpt.pos.sukiri_pos.seed;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import lk.acpt.pos.sukiri_pos.config.AppProperties;
import lk.acpt.pos.sukiri_pos.entity.User;
import lk.acpt.pos.sukiri_pos.entity.enums.Role;
import lk.acpt.pos.sukiri_pos.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Creates the default admin when the database is empty (spec §3), plus development sample data
 * (spec §10) when app.seed.sample-data=true.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    public static final String DEFAULT_ADMIN_PASSWORD = "admin123";
    public static final String SAMPLE_CASHIER_PASSWORD = "cashier123";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    @Override
    @Transactional
    public void run(String... args) {
        seedUsers();
    }

    private void seedUsers() {
        if (userRepository.count() > 0) {
            return;
        }
        createUser("admin", "Administrator", Role.ADMIN, DEFAULT_ADMIN_PASSWORD, true);
        log.warn("Created default admin user 'admin' with password '{}'. It must be changed on first login.",
                DEFAULT_ADMIN_PASSWORD);
        if (appProperties.getSeed().isSampleData()) {
            createUser("cashier1", "Sample Cashier", Role.CASHIER, SAMPLE_CASHIER_PASSWORD, false);
            log.info("Created sample cashier 'cashier1' / '{}'", SAMPLE_CASHIER_PASSWORD);
        }
    }

    private void createUser(String username, String fullName, Role role, String password, boolean mustChange) {
        User user = new User();
        user.setUsername(username);
        user.setFullName(fullName);
        user.setRole(role);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setActive(true);
        user.setMustChangePassword(mustChange);
        userRepository.save(user);
    }
}
