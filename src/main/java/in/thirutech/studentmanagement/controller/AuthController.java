package in.thirutech.studentmanagement.controller;

import jakarta.validation.Valid;

import in.thirutech.studentmanagement.dto.AdminProfileDTO;
import in.thirutech.studentmanagement.dto.AuthResponseDTO;
import in.thirutech.studentmanagement.dto.ChangePasswordDTO;
import in.thirutech.studentmanagement.dto.LoginRequestDTO;
import in.thirutech.studentmanagement.dto.UpdateAdminProfileDTO;
import in.thirutech.studentmanagement.security.JwtTokenService;
import in.thirutech.studentmanagement.service.AdminAccountService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenService jwtTokenService;
    private final AdminAccountService adminAccountService;

    public AuthController(
            AuthenticationManager authenticationManager,
            JwtTokenService jwtTokenService,
            AdminAccountService adminAccountService) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenService = jwtTokenService;
        this.adminAccountService = adminAccountService;
    }

    @PostMapping("/login")
    public AuthResponseDTO login(@Valid @RequestBody LoginRequestDTO request) {
        try {
            authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(
                            request.username().trim(), request.password()));
        } catch (AuthenticationException exception) {
            throw new BadCredentialsException("Invalid username or password");
        }
        AdminProfileDTO profile = adminAccountService.getCurrentProfileForUsername(
                request.username().trim());
        return new AuthResponseDTO(
                jwtTokenService.createToken(
                        profile.username(),
                        adminAccountService.getTokenVersionForUsername(profile.username())),
                "Bearer", jwtTokenService.getExpirationSeconds(), profile);
    }

    @GetMapping("/me")
    public AdminProfileDTO getProfile() {
        return adminAccountService.getCurrentProfile();
    }

    @PutMapping("/me")
    public AdminProfileDTO updateProfile(@Valid @RequestBody UpdateAdminProfileDTO request) {
        return adminAccountService.updateProfile(request);
    }

    @PutMapping("/password")
    public void changePassword(@Valid @RequestBody ChangePasswordDTO request) {
        adminAccountService.changePassword(request);
    }
}
