package com.softstar.jaspercard.service;

import com.lowagie.text.pdf.PdfReader;
import com.softstar.jaspercard.TestCards;
import com.softstar.jaspercard.config.CardProperties;
import com.softstar.jaspercard.dto.EmployeeCard;
import com.softstar.jaspercard.repository.EmployeeCardRepository;
import com.softstar.jaspercard.repository.EmployeeCardRepository.EmployeeRow;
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
class EmployeeCardServiceTest {

    private static final long SCHOOL = 100;
    private static final String DESIGN = "softstar";

    private final EmployeeCardRepository employees = mock(EmployeeCardRepository.class);
    private final LiferayImageClient images = mock(LiferayImageClient.class);
    private EmployeeCardService service;

    @BeforeEach
    void setUp() {
        CardProperties props = TestCards.properties(Path.of("templates"), Map.of(200L, "smart-ascension"),
                Map.of(SCHOOL, DESIGN));
        service = new EmployeeCardService(employees, images, new CardDesigns(new TemplateStore(props), props),
                new JasperPdfService());
    }

    @Test
    void everyEmployeeDesignPrintsAFrontAndABackOfTheSameSize() throws IOException {
        EmployeeCard card = card("U Aung Aung", TestCards.picture(300, 400, Color.GRAY));
        for (String design : service.designs()) {
            PdfReader pdf = new PdfReader(service.renderPdf(design, card));
            assertEquals(2, pdf.getNumberOfPages(), design);
            assertEquals(pdf.getPageSize(1).getWidth(), pdf.getPageSize(2).getWidth(), design);
            assertEquals(pdf.getPageSize(1).getHeight(), pdf.getPageSize(2).getHeight(), design);
        }
        assertTrue(service.designs().contains(DESIGN));
    }

    @Test
    void theSoftstarCardIsTwoByThreeInches() throws IOException {
        PdfReader pdf = new PdfReader(service.renderPdf(DESIGN, card("U Aung Aung", null)));
        assertEquals(2 * 72, pdf.getPageSize(1).getWidth());
        assertEquals(3 * 72, pdf.getPageSize(1).getHeight());
    }

    @Test
    void anEmployeeWithNothingFilledInStillPrints() throws IOException {
        EmployeeCard empty = new EmployeeCard(null, null, null, null, null, null, null);
        assertEquals(2, new PdfReader(service.renderPdf(DESIGN, empty)).getNumberOfPages());
    }

    @Test
    void gathersTheCardFromTheDatabaseAndLiferay() {
        byte[] photo = {1, 2, 3};
        when(employees.employee(SCHOOL, 7)).thenReturn(Optional.of(new EmployeeRow(
                "U Aung Aung", "EMP-7", "000000", "Developer", "a@example.com", "DEMO")));
        when(employees.photoPath(7)).thenReturn(Optional.of("/documents/1/2/a.jpg/x"));
        when(images.fetch("/documents/1/2/a.jpg/x")).thenReturn(photo);

        EmployeeCard card = service.card(SCHOOL, 7);

        assertEquals("U Aung Aung", card.name());
        assertEquals("EMP-7", card.code());
        assertEquals("000000", card.nrc());
        assertEquals("Developer", card.position());
        assertEquals("a@example.com", card.email());
        assertArrayEquals(photo, card.photo());
    }

    @Test
    void anEmployeeWithoutAPhotoStillHasACard() {
        when(employees.employee(SCHOOL, 7)).thenReturn(Optional.of(new EmployeeRow(
                "U Aung Aung", "EMP-7", null, null, null, "DEMO")));
        when(employees.photoPath(7)).thenReturn(Optional.empty());
        assertNull(service.card(SCHOOL, 7).photo());
    }

    @Test
    void someoneWhoIsNotAnActiveEmployeeIsNotFound() {
        when(employees.employee(SCHOOL, 9)).thenReturn(Optional.empty());
        CardProblemException e = assertThrows(CardProblemException.class, () -> service.card(SCHOOL, 9));
        assertEquals(HttpStatus.NOT_FOUND, e.status());
    }

    @Test
    void theEmployeeDesignIsSetApartFromTheStudentOne() {
        assertEquals(DESIGN, service.designFor(SCHOOL, null));
        // School 200 has a student design only
        assertEquals(HttpStatus.CONFLICT,
                assertThrows(CardProblemException.class, () -> service.designFor(200, null)).status());
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(CardProblemException.class, () -> service.designFor(SCHOOL, "smart-ascension")).status());
    }

    @Test
    void theFileIsNamedAfterTheEmployee() {
        assertEquals("DEMO_EC_EMP-7_UAungAung_260731155221.pdf",
                service.fileName(card("U Aung Aung", null), LocalDateTime.of(2026, 7, 31, 15, 52, 21)));
    }

    private static EmployeeCard card(String name, byte[] photo) {
        return new EmployeeCard("DEMO", name, "EMP-7", "12/AhBaCa(N)000000", "Developer", "a@example.com", photo);
    }
}
