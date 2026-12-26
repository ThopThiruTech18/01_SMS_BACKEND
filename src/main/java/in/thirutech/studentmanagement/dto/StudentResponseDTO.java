package in.thirutech.studentmanagement.dto;

import java.time.LocalDate;

public record StudentResponseDTO(
        Long id,
        String name,
        String email,
        String mobileNumber,
        String course,
        LocalDate joiningDate) {
}
