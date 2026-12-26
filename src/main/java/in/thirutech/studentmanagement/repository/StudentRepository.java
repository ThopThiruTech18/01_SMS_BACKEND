package in.thirutech.studentmanagement.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

import in.thirutech.studentmanagement.dto.CourseSummaryDTO;
import in.thirutech.studentmanagement.entity.Student;

public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByEmail(String email);

    boolean existsByEmail(String email);

    List<Student> findByCourse(String course);

    List<Student> findByNameContainingIgnoreCase(String name);

    List<Student> findTop5ByOrderByJoiningDateDescIdDesc();

    @Query("select new in.thirutech.studentmanagement.dto.CourseSummaryDTO(s.course, count(s)) "
            + "from Student s group by s.course order by s.course")
    List<CourseSummaryDTO> findCourseSummaries();
}
