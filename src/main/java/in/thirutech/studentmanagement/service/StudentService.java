package in.thirutech.studentmanagement.service;

import java.util.List;

import org.springframework.data.domain.Pageable;

import in.thirutech.studentmanagement.dto.PageResponseDTO;
import in.thirutech.studentmanagement.dto.StudentRequestDTO;
import in.thirutech.studentmanagement.dto.StudentResponseDTO;

public interface StudentService {

    StudentResponseDTO createStudent(StudentRequestDTO request);

    PageResponseDTO<StudentResponseDTO> getAllStudents(Pageable pageable);

    StudentResponseDTO getStudentById(Long id);

    StudentResponseDTO updateStudent(Long id, StudentRequestDTO request);

    void deleteStudent(Long id);

    List<StudentResponseDTO> searchStudents(String name, String email);

    List<StudentResponseDTO> getStudentsByCourse(String course);
}
