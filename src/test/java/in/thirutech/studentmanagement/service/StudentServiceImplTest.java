package in.thirutech.studentmanagement.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;

import in.thirutech.studentmanagement.dto.StudentRequestDTO;
import in.thirutech.studentmanagement.entity.Student;
import in.thirutech.studentmanagement.exception.DuplicateEmailException;
import in.thirutech.studentmanagement.exception.ResourceNotFoundException;
import in.thirutech.studentmanagement.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StudentServiceImplTest {

    @Mock
    private StudentRepository studentRepository;

    private StudentServiceImpl studentService;

    @BeforeEach
    void setUp() {
        studentService = new StudentServiceImpl(studentRepository);
    }

    @Test
    void createStudentRejectsAnEmailThatAlreadyExists() {
        StudentRequestDTO request = request("new@example.com");
        when(studentRepository.existsByEmail(request.email())).thenReturn(true);

        assertThatThrownBy(() -> studentService.createStudent(request))
                .isInstanceOf(DuplicateEmailException.class)
                .hasMessageContaining(request.email());
        verify(studentRepository, never()).saveAndFlush(any(Student.class));
    }

    @Test
    void updateStudentAllowsKeepingItsOwnEmail() {
        Student existing = new Student();
        existing.setId(7L);
        existing.setEmail("student@example.com");
        when(studentRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(studentRepository.existsByEmail("student@example.com")).thenReturn(true);
        when(studentRepository.saveAndFlush(any(Student.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = studentService.updateStudent(7L, request("student@example.com"));

        assertThat(response.id()).isEqualTo(7L);
        assertThat(response.email()).isEqualTo("student@example.com");
    }

    @Test
    void deleteStudentRejectsAnUnknownId() {
        when(studentRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> studentService.deleteStudent(404L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("404");
        verify(studentRepository, never()).delete(any(Student.class));
    }

    private StudentRequestDTO request(String email) {
        return new StudentRequestDTO(
                "Test Student", email, "9876543210", "Java Full Stack",
                LocalDate.of(2026, 12, 24));
    }
}
