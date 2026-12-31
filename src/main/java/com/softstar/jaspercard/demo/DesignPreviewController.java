package com.softstar.jaspercard.demo;

import com.softstar.jaspercard.dto.EmployeeCard;
import com.softstar.jaspercard.dto.StudentCard;
import com.softstar.jaspercard.service.EmployeeCardService;
import com.softstar.jaspercard.service.StudentCardService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

import java.util.List;

/**
 * Prints a design with made-up data, so a layout can be looked at without a
 * database, a school or a person. Open {@code /preview} for the list,
 * {@code /preview?design=smart-ascension} for a student design and
 * {@code /preview?type=employee&design=softstar} for an employee one.
 * <p>
 * Not under /api, so a browser can open it without a key, and off unless
 * {@code card.demo-enabled=true}.
 */
@RestController
@ConditionalOnProperty(prefix = "card", name = "demo-enabled", havingValue = "true")
public class DesignPreviewController {

    private final StudentCardService students;
    private final EmployeeCardService employees;

    public DesignPreviewController(StudentCardService students, EmployeeCardService employees) {
        this.students = students;
        this.employees = employees;
    }

    @GetMapping(value = "/preview", params = "!design", produces = MediaType.TEXT_HTML_VALUE)
    public String index() {
        return """
                <!doctype html><meta charset="utf-8"><title>Card design preview</title>
                <h1>Card designs</h1>
                <p>Each link prints the design with made-up data. Add <code>&amp;name=...</code>
                   to try another name, or <code>&amp;photo=false</code> for a card without a photo.</p>
                """ + links("Student", "/preview?design=", students.designs())
                + links("Employee", "/preview?type=employee&amp;design=", employees.designs());
    }

    private static String links(String heading, String link, List<String> designs) {
        StringBuilder html = new StringBuilder("<h2>" + heading + "</h2>\n");
        for (String code : designs) {
            String safe = HtmlUtils.htmlEscape(code);
            html.append("<p><a href=\"").append(link).append(safe).append("\">")
                    .append(safe).append("</a></p>\n");
        }
        return html.toString();
    }

    @GetMapping(value = "/preview", params = {"design", "type!=employee"})
    public ResponseEntity<byte[]> student(@RequestParam String design,
                                          @RequestParam(defaultValue = "Mg Aung Aung (Sample)") String name,
                                          @RequestParam(defaultValue = "true") boolean photo) {
        return pdf(students.renderPdf(design, new StudentCard("DEMO", name, "SK-0000", "KG", "2026-2027",
                "00000000-0000-4000-8000-000000000000", photo ? SampleImages.portrait() : null)));
    }

    @GetMapping(value = "/preview", params = {"design", "type=employee"})
    public ResponseEntity<byte[]> employee(@RequestParam String design,
                                           @RequestParam(defaultValue = "U Aung Aung (Sample)") String name,
                                           @RequestParam(defaultValue = "Senior Developer") String position,
                                           @RequestParam(defaultValue = "true") boolean photo) {
        return pdf(employees.renderPdf(design, new EmployeeCard("DEMO", name, "EMP-0000",
                "12/AhBaCa(N)000000", position, "sample.employee@example.com",
                photo ? SampleImages.portrait() : null)));
    }

    private static ResponseEntity<byte[]> pdf(byte[] bytes) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"preview.pdf\"")
                .body(bytes);
    }
}
