package com.softstar.jaspercard.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/** Reads what an employee card prints from the SMG database. SELECT only. */
@Repository
public class EmployeeCardRepository {

    private final JdbcTemplate jdbc;

    public EmployeeCardRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record EmployeeRow(String fullName, String code, String nrc, String jobTitle, String email,
                              String schoolCode) {
    }

    /**
     * One active employee of the school. Employees belong to a school through
     * their Liferay user's membership of the school's site.
     * TODO confirm fsdata_employee.registrationId and nrcnumber: they are named
     * after the same columns of fsdata_student.
     */
    public Optional<EmployeeRow> employee(long schoolId, long employeeId) {
        return jdbc.query("""
                SELECT TRIM(CONCAT_WS(' ', u.firstName, NULLIF(u.middleName, ''), u.lastName)) AS fullName,
                       e.registrationId, e.nrcnumber, u.jobTitle, u.emailAddress, sch.schoolCode
                FROM fsdata_employee e
                JOIN user_ u                ON u.userId = e.loginUserId
                JOIN users_groups ug        ON ug.userId = u.userId
                LEFT JOIN fsdata_school sch ON sch.schoolId = ug.groupId
                WHERE ug.groupId = ? AND e.employeeId = ? AND e.employeeStatus = 'A'
                LIMIT 1
                """,
                (rs, i) -> new EmployeeRow(
                        rs.getString("fullName"), rs.getString("registrationId"), rs.getString("nrcnumber"),
                        rs.getString("jobTitle"), rs.getString("emailAddress"), rs.getString("schoolCode")),
                schoolId, employeeId)
                .stream().findFirst();
    }

    /**
     * Liferay path of the employee's latest photo, if one was uploaded. The
     * documents are the employee's own, so another person's photo is never read.
     * TODO confirm the docType a photo is stored under; "Signature" is the only
     * one known.
     */
    public Optional<String> photoPath(long employeeId) {
        return jdbc.query("""
                SELECT f.groupId, f.folderId, f.title, f.uuid_
                FROM fsdatamodule_employeedocument d
                JOIN dlfileentry f ON f.fileEntryId = d.dlFileId
                WHERE d.employeeId = ?
                  AND LOWER(REPLACE(d.docType, ' ', '')) IN ('photo', 'profile', 'profilephoto', 'profilepicture')
                ORDER BY f.fileEntryId DESC
                LIMIT 1
                """,
                (rs, i) -> LiferayDocument.path(rs), employeeId)
                .stream().findFirst();
    }
}
