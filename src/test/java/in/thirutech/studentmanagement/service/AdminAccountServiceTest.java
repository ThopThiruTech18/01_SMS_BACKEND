package in.thirutech.studentmanagement.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import in.thirutech.studentmanagement.dto.ChangePasswordDTO;
import in.thirutech.studentmanagement.dto.UpdateAdminProfileDTO;
import in.thirutech.studentmanagement.entity.AdminUser;
import in.thirutech.studentmanagement.exception.DuplicateEmailException;
import in.thirutech.studentmanagement.exception.InvalidRequestException;
import in.thirutech.studentmanagement.repository.AdminUserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AdminAccountServiceTest {

    @Mock
    private AdminUserRepository adminUserRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AdminAccountService service;
    private AdminUser admin;

    @BeforeEach
    void setUp() {
        service = new AdminAccountService(adminUserRepository, passwordEncoder);
        admin = new AdminUser();
        admin.setId(1L);
        admin.setUsername("admin");
        admin.setDisplayName("Administrator");
        admin.setEmail("admin@example.com");
        admin.setPasswordHash("encoded-current");
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin", null));
        when(adminUserRepository.findByUsername("admin")).thenReturn(Optional.of(admin));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void profileUpdateRejectsAnEmailOwnedByAnotherAdmin() {
        when(adminUserRepository.existsByEmailAndIdNot("taken@example.com", 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.updateProfile(
                new UpdateAdminProfileDTO("Administrator", "taken@example.com")))
                .isInstanceOf(DuplicateEmailException.class);
        verify(adminUserRepository, never()).save(admin);
    }

    @Test
    void passwordChangeRejectsAnIncorrectCurrentPassword() {
        when(passwordEncoder.matches("wrong-password", "encoded-current")).thenReturn(false);

        assertThatThrownBy(() -> service.changePassword(
                new ChangePasswordDTO("wrong-password", "a-new-password-123")))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("Current password");
        verify(adminUserRepository, never()).save(admin);
    }

    @Test
    void passwordChangeStoresOnlyTheEncodedNewPassword() {
        when(passwordEncoder.matches("current-password", "encoded-current")).thenReturn(true);
        when(passwordEncoder.matches("a-new-password-123", "encoded-current")).thenReturn(false);
        when(passwordEncoder.encode("a-new-password-123")).thenReturn("encoded-new-password");

        service.changePassword(new ChangePasswordDTO(
                "current-password", "a-new-password-123"));

        assertThat(admin.getPasswordHash()).isEqualTo("encoded-new-password");
        assertThat(admin.getTokenVersion()).isEqualTo(1);
        verify(adminUserRepository).save(admin);
    }
}
