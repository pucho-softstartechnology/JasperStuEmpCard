package com.softstar.jaspercard.dto;

/**
 * What an employee's card prints.
 *
 * @param schoolCode the school's short code, used in the file name only
 * @param name       the name as printed
 * @param code       the "ID" line
 * @param nrc        the "NRC" line
 * @param position   the "Position" line
 * @param email      the line at the foot of the front
 * @param photo      the photo's bytes as uploaded, or null when there is none
 */
public record EmployeeCard(String schoolCode, String name, String code, String nrc, String position,
                           String email, byte[] photo) {
}
