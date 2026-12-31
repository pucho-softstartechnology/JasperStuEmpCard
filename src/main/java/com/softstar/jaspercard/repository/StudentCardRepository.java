package com.softstar.jaspercard.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/** Reads what a student card prints from the SMG database. SELECT only. */
@Repository
public class StudentCardRepository {

    /** fsdatamodule_batchstudents.batchStuStatus of an enrolment that was taken back. */
    private static final int DEACTIVATED = 4;

    private final JdbcTemplate jdbc;

    public StudentCardRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record StudentRow(String uuid, String fullName, String englishName, String registrationId,
                             String gradeName, String academicYear, String schoolCode) {
    }

    /**
     * One student in one class. School, class and student have to belong together,
     * so a guessed id does not print a card from another school.
     */
    public Optional<StudentRow> student(long schoolId, long batchId, long studentId) {
        return jdbc.query("""
                SELECT s.uuid_, s.fullName, s.englishName, s.registrationId,
                       c.courseName, ay.academicYearName, sch.schoolCode
                FROM fsdatamodule_batchstudents bs
                JOIN fsdata_student s       ON s.studentId = bs.studentId
                JOIN fsdata_batch b         ON b.batchId = bs.batchId
                JOIN fsdata_courses c       ON c.courseId = b.courseId
                JOIN fsdata_academicyear ay ON ay.academicYearId = b.academicYearId
                LEFT JOIN fsdata_school sch ON sch.schoolId = bs.schoolId
                WHERE bs.schoolId = ? AND bs.batchId = ? AND bs.studentId = ?
                  AND bs.batchStuStatus <> ?
                LIMIT 1
                """,
                (rs, i) -> new StudentRow(
                        rs.getString("uuid_"), rs.getString("fullName"), rs.getString("englishName"),
                        rs.getString("registrationId"), rs.getString("courseName"),
                        rs.getString("academicYearName"), rs.getString("schoolCode")),
                schoolId, batchId, studentId, DEACTIVATED)
                .stream().findFirst();
    }

    /** Liferay path of the student's latest profile picture, if one was uploaded. */
    public Optional<String> photoPath(long studentId) {
        return jdbc.query("""
                SELECT f.groupId, f.folderId, f.title, f.uuid_
                FROM fsdatamodule_fsdocuments d
                JOIN dlfileentry f ON f.fileEntryId = d.dlFileId
                WHERE d.personType = 1 AND d.personId = ? AND d.docPurpose = 'profilePicture'
                ORDER BY f.fileEntryId DESC
                LIMIT 1
                """,
                (rs, i) -> "/documents/" + rs.getLong("groupId") + "/" + rs.getLong("folderId")
                        + "/" + rs.getString("title") + "/" + rs.getString("uuid_"),
                studentId)
                .stream().findFirst();
    }
}
