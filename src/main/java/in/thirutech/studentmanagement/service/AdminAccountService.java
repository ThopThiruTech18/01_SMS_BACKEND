package in.thirutech.studentmanagement.service;

import java.nio.charset.StandardCharsets;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import in.thirutech.studentmanagement.dto.AdminProfileDTO;
import in.thirutech.studentmanagement.dto.ChangePasswordDTO;
import in.thirutech.studentmanagement.dto.UpdateAdminProfileDTO;
import in.thirutech.studentmanagement.entity.AdminUser;
import in.thirutech.studentmanagement.exception.DuplicateEmailException;
import in.thirutech.studentmanagement.exception.InvalidRequestException;
import in.thirutech.studentmanagement.exception.ResourceNotFoundException;
import in.thirutech.studentmanagement.repository.AdminUserRepository;

@Service
@Transactional
public class AdminAccountService {

    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminAccountService(
            AdminUserRepository adminUserRepository,
            PasswordEncoder passwordEncoder) {
        this.adminUserRepository = adminUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public AdminProfileDTO getCurrentProfile() {
        return toProfile(getCurrentAdmin());
    }

    @Transactional(readOnly = true)
    public AdminProfileDTO getCurrentProfileForUsername(String username) {
        return adminUserRepository.findByUsername(username)
                .map(this::toProfile)
                .orElseThrow(() -> new ResourceNotFoundException("Administrator account not found"));
    }

    @Transactional(readOnly = true)
    public int getTokenVersionForUsername(String username) {
        return adminUserRepository.findByUsername(username)
                .map(AdminUser::getTokenVersion)
                .orElseThrow(() -> new ResourceNotFoundException("Administrator account not found"));
    }

    public AdminProfileDTO updateProfile(UpdateAdminProfileDTO request) {
        AdminUser admin = getCurrentAdmin();
        String email = request.email().trim();
        if (adminUserRepository.existsByEmailAndIdNot(email, admin.getId())) {
            throw new DuplicateEmailException("An administrator with this email already exists");
        }
        admin.setDisplayName(request.displayName().trim());
        admin.setEmail(email);
        return toProfile(adminUserRepository.save(admin));
    }

    public void changePassword(ChangePasswordDTO request) {
        AdminUser admin = getCurrentAdmin();
        if (!passwordEncoder.matches(request.currentPassword(), admin.getPasswordHash())) {
            throw new InvalidRequestException("Current password is incorrect");
        }
        if (request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new InvalidRequestException("New password must be no more than 72 UTF-8 bytes");
        }
        if (passwordEncoder.matches(request.newPassword(), admin.getPasswordHash())) {
            throw new InvalidRequestException("New password must be different from the current password");
        }
        admin.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        admin.setTokenVersion(admin.getTokenVersion() + 1);
        adminUserRepository.save(admin);
    }

    private AdminUser getCurrentAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null) {
            throw new ResourceNotFoundException("Administrator account not found");
        }
        return adminUserRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Administrator account not found"));
    }

    private AdminProfileDTO toProfile(AdminUser admin) {
        return new AdminProfileDTO(admin.getUsername(), admin.getDisplayName(), admin.getEmail());
    }
}
