package com.softstar.jaspercard.dto;

/**
 * What a student's card prints.
 *
 * @param schoolCode     the school's short code, used in the file name only
 * @param name           the name as printed
 * @param registrationId the "Student ID" line
 * @param gradeName      the "Grade" line
 * @param academicYear   for example "2025-2026"
 * @param qrValue        the text the QR code holds
 * @param photo          the photo's bytes as uploaded, or null when there is none
 */
public record StudentCard(String schoolCode, String name, String registrationId, String gradeName,
                          String academicYear, String qrValue, byte[] photo) {
}
