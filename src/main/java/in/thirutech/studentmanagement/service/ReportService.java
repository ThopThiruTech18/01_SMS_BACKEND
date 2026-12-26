package in.thirutech.studentmanagement.service;

import java.util.List;

import in.thirutech.studentmanagement.dto.CourseSummaryDTO;
import in.thirutech.studentmanagement.dto.ReportSummaryDTO;
import in.thirutech.studentmanagement.dto.StudentResponseDTO;
import in.thirutech.studentmanagement.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {

    private final StudentRepository studentRepository;

    public ReportService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    @Transactional(readOnly = true)
    public List<CourseSummaryDTO> getCourses() {
        return studentRepository.findCourseSummaries();
    }

    @Transactional(readOnly = true)
    public ReportSummaryDTO getSummary() {
        List<StudentResponseDTO> recentStudents =
                studentRepository.findTop5ByOrderByJoiningDateDescIdDesc().stream()
                        .map(student -> new StudentResponseDTO(
                                student.getId(), student.getName(), student.getEmail(),
                                student.getMobileNumber(), student.getCourse(), student.getJoiningDate()))
                        .toList();
        return new ReportSummaryDTO(
                studentRepository.count(), getCourses(), recentStudents);
    }
}
