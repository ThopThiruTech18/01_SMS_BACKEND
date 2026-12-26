package in.thirutech.studentmanagement.security;

import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import in.thirutech.studentmanagement.entity.AdminUser;
import in.thirutech.studentmanagement.repository.AdminUserRepository;

@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String password;
    private final String displayName;
    private final String email;

    public AdminBootstrapRunner(
            AdminUserRepository adminUserRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.username}") String username,
            @Value("${app.admin.password}") String password,
            @Value("${app.admin.display-name}") String displayName,
            @Value("${app.admin.email}") String email) {
        this.adminUserRepository = adminUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.password = password;
        this.displayName = displayName;
        this.email = email;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        if (adminUserRepository.count() > 0) {
            return;
        }
        if (username.isBlank() || password.isBlank()) {
            throw new IllegalStateException(
                    "Set ADMIN_USERNAME and ADMIN_PASSWORD to provision the first administrator");
        }
        int passwordBytes = password.getBytes(StandardCharsets.UTF_8).length;
        if (password.length() < 12 || passwordBytes > 72) {
            throw new IllegalStateException(
                    "ADMIN_PASSWORD must be at least 12 characters and at most 72 UTF-8 bytes");
        }

        AdminUser admin = new AdminUser();
        admin.setUsername(username.trim());
        admin.setDisplayName(displayName.trim());
        admin.setEmail(email.trim());
        admin.setPasswordHash(passwordEncoder.encode(password));
        adminUserRepository.save(admin);
    }
}
