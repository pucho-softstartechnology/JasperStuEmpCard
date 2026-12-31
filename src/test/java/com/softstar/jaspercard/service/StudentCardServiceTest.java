package com.softstar.jaspercard.service;

import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfReader;
import com.softstar.jaspercard.TestCards;
import com.softstar.jaspercard.config.CardProperties;
import com.softstar.jaspercard.dto.StudentCard;
import com.softstar.jaspercard.repository.StudentCardRepository;
import com.softstar.jaspercard.repository.StudentCardRepository.StudentRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.awt.Color;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Runs against the designs in templates/, so a design that does not print fails here. */
class StudentCardServiceTest {

    private static final long SCHOOL = 100;
    private static final String DESIGN = "smart-ascension";

    private final StudentCardRepository students = mock(StudentCardRepository.class);
    private final LiferayImageClient images = mock(LiferayImageClient.class);
    private StudentCardService service;

    @BeforeEach
    void setUp() {
        CardProperties props = TestCards.properties(Path.of("templates"), Map.of(SCHOOL, DESIGN), Map.of());
        service = new StudentCardService(students, images, new CardDesigns(new TemplateStore(props), props),
                new JasperPdfService());
    }

    @Test
    void everyStudentDesignPrintsAFrontAndABack() throws IOException {
        StudentCard card = card("Mg Aung Aung (Sample)", TestCards.picture(300, 400, Color.GRAY));
        for (String design : service.designs()) {
            PdfReader pdf = new PdfReader(service.renderPdf(design, card));
            assertEquals(2, pdf.getNumberOfPages(), design);
            assertCr80(pdf.getPageSize(1));
            assertCr80(pdf.getPageSize(2));
        }
        assertTrue(service.designs().contains(DESIGN));
    }

    @Test
    void aStudentWithNothingFilledInStillPrints() throws IOException {
        StudentCard empty = new StudentCard(null, null, null, null, null, null, null);
        assertEquals(2, new PdfReader(service.renderPdf(DESIGN, empty)).getNumberOfPages());
    }

    @Test
    void anUnreadablePhotoIsLeftOut() throws IOException {
        StudentCard card = card("Mg Aung Aung", "not a picture".getBytes());
        assertEquals(2, new PdfReader(service.renderPdf(DESIGN, card)).getNumberOfPages());
    }

    @Test
    void gathersTheCardFromTheDatabaseAndLiferay() {
        byte[] photo = {1, 2, 3};
        when(students.student(SCHOOL, 30, 1)).thenReturn(Optional.of(row("Mg Aung Aung")));
        when(students.photoPath(1)).thenReturn(Optional.of("/documents/1/2/a.jpg/x"));
        when(images.fetch("/documents/1/2/a.jpg/x")).thenReturn(photo);

        StudentCard card = service.card(SCHOOL, 30, 1);

        assertEquals("Mg Aung Aung", card.name());
        assertEquals("SK-0001", card.registrationId());
        assertEquals("KG", card.gradeName());
        assertEquals("2026-2027", card.academicYear());
        assertEquals("uuid-1", card.qrValue());
        assertArrayEquals(photo, card.photo());
    }

    @Test
    void theFullNameStandsInForAMissingEnglishName() {
        when(students.student(SCHOOL, 30, 1)).thenReturn(Optional.of(row(" ")));
        when(students.photoPath(1)).thenReturn(Optional.empty());

        StudentCard card = service.card(SCHOOL, 30, 1);

        assertEquals("Aung Aung Full", card.name());
        assertNull(card.photo());
    }

    @Test
    void aStudentOutsideTheClassIsNotFound() {
        when(students.student(SCHOOL, 30, 9)).thenReturn(Optional.empty());
        CardProblemException e = assertThrows(CardProblemException.class, () -> service.card(SCHOOL, 30, 9));
        assertEquals(HttpStatus.NOT_FOUND, e.status());
    }

    @Test
    void theDesignIsTheOneAskedForOrTheSchoolsOwn() {
        assertEquals(DESIGN, service.designFor(SCHOOL, null));
        assertEquals(DESIGN, service.designFor(999, " " + DESIGN + " "));
    }

    @Test
    void aSchoolWithoutADesignIsRefusedRatherThanGivenAnotherSchools() {
        CardProblemException e = assertThrows(CardProblemException.class, () -> service.designFor(999, ""));
        assertEquals(HttpStatus.CONFLICT, e.status());
    }

    @Test
    void aDesignOutsideTheTemplatesFolderIsRefused() {
        for (String code : new String[]{"nope", "../" + DESIGN}) {
            CardProblemException e = assertThrows(CardProblemException.class,
                    () -> service.renderPdf(code, card("A", null)));
            assertEquals(HttpStatus.BAD_REQUEST, e.status());
        }
    }

    @Test
    void theFileIsNamedAfterTheStudent() {
        String name = service.fileName(card("Mg Aung Aung (J-me)", null), LocalDateTime.of(2026, 7, 31, 15, 52, 21));
        assertEquals("DEMO_SC_gKG_SK-0001_MgAungAungJ-me_260731155221.pdf", name);
    }

    private static StudentRow row(String englishName) {
        return new StudentRow("uuid-1", "Aung Aung Full", englishName, "SK-0001", "KG", "2026-2027", "DEMO");
    }

    private static StudentCard card(String name, byte[] photo) {
        return new StudentCard("DEMO", name, "SK-0001", "KG", "2026-2027", "uuid-1", photo);
    }

    private static void assertCr80(Rectangle page) {
        assertEquals(153, page.getWidth());
        assertEquals(243, page.getHeight());
    }
}
