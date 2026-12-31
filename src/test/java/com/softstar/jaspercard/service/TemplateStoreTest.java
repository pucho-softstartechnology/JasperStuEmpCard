package com.softstar.jaspercard.service;

import com.softstar.jaspercard.TestCards;
import net.sf.jasperreports.engine.JasperReport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TemplateStoreTest {

    @TempDir
    Path folder;

    private TemplateStore store;

    @BeforeEach
    void setUp() throws IOException {
        write("student-one-front.jrxml", "first");
        write("student-one-back.jrxml", "back");
        store = new TemplateStore(TestCards.properties(folder, Map.of(), Map.of()));
    }

    @Test
    void listsOnlyDesignsWithBothSides() throws IOException {
        write("student-half-front.jrxml", "half");
        assertEquals(List.of("one"), store.designs(CardKind.STUDENT));
    }

    @Test
    void keepsTheKindsApart() throws IOException {
        write("employee-two-front.jrxml", "front");
        write("employee-two-back.jrxml", "back");
        assertEquals(List.of("one"), store.designs(CardKind.STUDENT));
        assertEquals(List.of("two"), store.designs(CardKind.EMPLOYEE));
    }

    @Test
    void compilesOnceUntilTheFileChanges() throws IOException {
        JasperReport first = store.sides(CardKind.STUDENT, "one").front();
        assertSame(first, store.sides(CardKind.STUDENT, "one").front());

        write("student-one-front.jrxml", "second-longer");
        assertEquals("second-longer", store.sides(CardKind.STUDENT, "one").front().getName());
    }

    @Test
    void aBrokenEditKeepsTheLastGoodDesignAndAFixIsPickedUp() throws IOException {
        JasperReport good = store.sides(CardKind.STUDENT, "one").front();

        Files.writeString(folder.resolve("student-one-front.jrxml"), "<jasperReport");
        assertSame(good, store.sides(CardKind.STUDENT, "one").front());

        write("student-one-front.jrxml", "fixed-again");
        assertEquals("fixed-again", store.sides(CardKind.STUDENT, "one").front().getName());
    }

    @Test
    void aDesignThatNeverCompiledIsNamedInTheError() throws IOException {
        Files.writeString(folder.resolve("student-one-back.jrxml"), "<jasperReport");
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> store.sides(CardKind.STUDENT, "one"));
        assertTrue(e.getMessage().contains("student-one-back.jrxml"), e.getMessage());
    }

    private void write(String file, String name) throws IOException {
        Files.writeString(folder.resolve(file), """
                <jasperReport name="%s" language="java" pageWidth="153" pageHeight="243" columnWidth="153"
                              leftMargin="0" rightMargin="0" topMargin="0" bottomMargin="0"/>
                """.formatted(name));
    }
}
