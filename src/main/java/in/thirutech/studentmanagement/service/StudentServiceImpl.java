package in.thirutech.studentmanagement.service;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import in.thirutech.studentmanagement.dto.PageResponseDTO;
import in.thirutech.studentmanagement.dto.StudentRequestDTO;
import in.thirutech.studentmanagement.dto.StudentResponseDTO;
import in.thirutech.studentmanagement.entity.Student;
import in.thirutech.studentmanagement.exception.DuplicateEmailException;
import in.thirutech.studentmanagement.exception.InvalidRequestException;
import in.thirutech.studentmanagement.exception.ResourceNotFoundException;
import in.thirutech.studentmanagement.repository.StudentRepository;

@Service
@Transactional
public class StudentServiceImpl implements StudentService {

    private final StudentRepository studentRepository;

    public StudentServiceImpl(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    @Override
    public StudentResponseDTO createStudent(StudentRequestDTO request) {
        if (studentRepository.existsByEmail(request.email())) {
            throw duplicateEmail(request.email());
        }

        Student student = new Student();
        applyRequest(student, request);
        return saveAndMap(student);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponseDTO<StudentResponseDTO> getAllStudents(Pageable pageable) {
        Page<StudentResponseDTO> page = studentRepository.findAll(pageable).map(this::toResponse);
        return new PageResponseDTO<>(
                page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(),
                page.getTotalPages(), page.isFirst(), page.isLast(), page.isEmpty());
    }

    @Override
    @Transactional(readOnly = true)
    public StudentResponseDTO getStudentById(Long id) {
        return toResponse(findStudent(id));
    }

    @Override
    public StudentResponseDTO updateStudent(Long id, StudentRequestDTO request) {
        Student student = findStudent(id);
        if (studentRepository.existsByEmail(request.email())
                && !student.getEmail().equalsIgnoreCase(request.email())) {
            throw duplicateEmail(request.email());
        }

        applyRequest(student, request);
        return saveAndMap(student);
    }

    @Override
    public void deleteStudent(Long id) {
        Student student = findStudent(id);
        studentRepository.delete(student);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentResponseDTO> searchStudents(String name, String email) {
        boolean hasName = name != null && !name.isBlank();
        boolean hasEmail = email != null && !email.isBlank();
        if (hasName == hasEmail) {
            throw new InvalidRequestException("Provide exactly one non-blank search parameter: name or email");
        }

        if (hasEmail) {
            return studentRepository.findByEmail(email.trim())
                    .map(student -> List.of(toResponse(student)))
                    .orElseGet(List::of);
        }
        return studentRepository.findByNameContainingIgnoreCase(name.trim())
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentResponseDTO> getStudentsByCourse(String course) {
        if (course == null || course.isBlank()) {
            throw new InvalidRequestException("Course must not be blank");
        }
        return studentRepository.findByCourse(course.trim())
                .stream().map(this::toResponse).toList();
    }

    private Student findStudent(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));
    }

    private StudentResponseDTO saveAndMap(Student student) {
        try {
            return toResponse(studentRepository.saveAndFlush(student));
        } catch (DataIntegrityViolationException exception) {
            throw duplicateEmail(student.getEmail());
        }
    }

    private void applyRequest(Student student, StudentRequestDTO request) {
        student.setName(request.name().trim());
        student.setEmail(request.email().trim());
        student.setMobileNumber(request.mobileNumber().trim());
        student.setCourse(request.course().trim());
        student.setJoiningDate(request.joiningDate());
    }

    private StudentResponseDTO toResponse(Student student) {
        return new StudentResponseDTO(
                student.getId(), student.getName(), student.getEmail(),
                student.getMobileNumber(), student.getCourse(), student.getJoiningDate());
    }

    private DuplicateEmailException duplicateEmail(String email) {
        return new DuplicateEmailException("A student with email '" + email + "' already exists");
    }
}
