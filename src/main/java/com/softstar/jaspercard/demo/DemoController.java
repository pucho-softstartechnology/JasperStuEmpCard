package com.softstar.jaspercard.demo;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Read-only lookups for finding the ids a card needs: school, academic year,
 * class, student, employee. Off unless {@code card.demo-enabled=true}, so they stay out of
 * production.
 */
@RestController
@RequestMapping("/api/demo")
@ConditionalOnProperty(prefix = "card", name = "demo-enabled", havingValue = "true")
public class DemoController {

    private final JdbcTemplate jdbc;

    public DemoController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** schoolId is the Liferay groupId. */
    @GetMapping("/schools")
    public List<Map<String, Object>> schools() {
        return jdbc.query("""
                SELECT schoolId AS id, CONCAT_WS(' - ', schoolCode, schoolName) AS name
                FROM fsdata_school
                ORDER BY name
                """, DemoController::idName);
    }

    @GetMapping("/academic-years")
    public List<Map<String, Object>> academicYears(@RequestParam long schoolId) {
        return jdbc.query("""
                SELECT academicYearId AS id, academicYearName AS name
                FROM fsdata_academicyear
                WHERE schoolId = ?
                ORDER BY academicYearId DESC
                """, DemoController::idName, schoolId);
    }

    /** The classes that hold students in the year; a class's id is the card's batchId. */
    @GetMapping("/batches")
    public List<Map<String, Object>> batches(@RequestParam long schoolId, @RequestParam long academicYearId) {
        return jdbc.query("""
                SELECT b.batchId AS id, CONCAT(c.courseName, ' - ', b.batchName) AS name
                FROM fsdatamodule_batchstudents bs
                JOIN fsdata_batch b   ON b.batchId = bs.batchId
                JOIN fsdata_courses c ON c.courseId = b.courseId
                WHERE bs.schoolId = ? AND bs.academicYearId = ? AND bs.batchStuStatus <> 4
                GROUP BY b.batchId, c.courseName, b.batchName
                ORDER BY c.courseName, b.batchName
                """, DemoController::idName, schoolId, academicYearId);
    }

    @GetMapping("/students")
    public List<Map<String, Object>> students(@RequestParam long schoolId, @RequestParam long batchId) {
        return jdbc.query("""
                SELECT s.studentId AS id, s.fullName AS name
                FROM fsdatamodule_batchstudents bs
                JOIN fsdata_student s ON s.studentId = bs.studentId
                WHERE bs.schoolId = ? AND bs.batchId = ? AND bs.batchStuStatus <> 4
                ORDER BY s.fullName
                """, DemoController::idName, schoolId, batchId);
    }

    /** Active employees; an employee's id is the card's employeeId. */
    @GetMapping("/employees")
    public List<Map<String, Object>> employees(@RequestParam long schoolId) {
        return jdbc.query("""
                SELECT e.employeeId AS id,
                       CONCAT_WS(' - ', TRIM(CONCAT_WS(' ', u.firstName, NULLIF(u.middleName, ''), u.lastName)),
                                 NULLIF(u.jobTitle, '')) AS name
                FROM fsdata_employee e
                JOIN user_ u         ON u.userId = e.loginUserId
                JOIN users_groups ug ON ug.userId = u.userId
                WHERE ug.groupId = ? AND e.employeeStatus = 'A'
                ORDER BY name
                """, DemoController::idName, schoolId);
    }

    private static Map<String, Object> idName(ResultSet rs, int row) throws SQLException {
        String name = rs.getString("name");
        return Map.of("id", rs.getLong("id"), "name", name == null ? "" : name.trim());
    }
}
