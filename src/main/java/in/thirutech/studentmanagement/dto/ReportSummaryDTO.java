package in.thirutech.studentmanagement.dto;

import java.util.List;

public record ReportSummaryDTO(
        long totalStudents,
        List<CourseSummaryDTO> courses,
        List<StudentResponseDTO> recentStudents) {
}
