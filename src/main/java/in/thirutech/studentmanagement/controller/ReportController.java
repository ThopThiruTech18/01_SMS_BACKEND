package in.thirutech.studentmanagement.controller;

import java.util.List;

import in.thirutech.studentmanagement.dto.CourseSummaryDTO;
import in.thirutech.studentmanagement.dto.ReportSummaryDTO;
import in.thirutech.studentmanagement.service.ReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/api/courses")
    public List<CourseSummaryDTO> getCourses() {
        return reportService.getCourses();
    }

    @GetMapping("/api/reports/summary")
    public ReportSummaryDTO getSummary() {
        return reportService.getSummary();
    }
}
