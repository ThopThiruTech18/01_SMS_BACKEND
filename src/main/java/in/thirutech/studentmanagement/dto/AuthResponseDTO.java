package in.thirutech.studentmanagement.dto;

public record AuthResponseDTO(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        AdminProfileDTO user) {
}
