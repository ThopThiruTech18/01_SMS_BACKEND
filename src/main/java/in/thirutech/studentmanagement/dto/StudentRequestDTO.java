package in.thirutech.studentmanagement.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record StudentRequestDTO(
        @NotBlank(message = "Name is required")
        @Size(max = 100, message = "Name must not exceed 100 characters")
        String name,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be a valid email address")
        @Size(max = 150, message = "Email must not exceed 150 characters")
        String email,

        @NotBlank(message = "Mobile number is required")
        @Pattern(regexp = "^\\+?[0-9]{10,15}$",
                message = "Mobile number must contain 10 to 15 digits and may start with +")
        String mobileNumber,

        @NotBlank(message = "Course is required")
        @Size(max = 100, message = "Course must not exceed 100 characters")
        String course,

        @NotNull(message = "Joining date is required")
        LocalDate joiningDate) {
}
