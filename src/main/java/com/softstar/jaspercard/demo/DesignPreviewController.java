package com.softstar.jaspercard.demo;

import com.softstar.jaspercard.dto.StudentCard;
import com.softstar.jaspercard.service.StudentCardService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

/**
 * Prints a design with made-up data, so a layout can be looked at without a
 * database, a school or a student. Open {@code /preview} for the list and
 * {@code /preview?design=smart-ascension} for one design.
 * <p>
 * Not under /api, so a browser can open it without a key, and off unless
 * {@code card.demo-enabled=true}.
 */
@RestController
@ConditionalOnProperty(prefix = "card", name = "demo-enabled", havingValue = "true")
public class DesignPreviewController {

    private final StudentCardService cards;

    public DesignPreviewController(StudentCardService cards) {
        this.cards = cards;
    }

    @GetMapping(value = "/preview", params = "!design", produces = MediaType.TEXT_HTML_VALUE)
    public String index() {
        StringBuilder html = new StringBuilder("""
                <!doctype html><meta charset="utf-8"><title>Card design preview</title>
                <h1>Student card designs</h1>
                <p>Each link prints the design with made-up data. Add <code>&amp;name=...</code>
                   to try another name, or <code>&amp;photo=false</code> for a student without a photo.</p>
                """);
        for (String code : cards.designs()) {
            String safe = HtmlUtils.htmlEscape(code);
            html.append("<p><a href=\"/preview?design=").append(safe).append("\">").append(safe).append("</a></p>\n");
        }
        return html.toString();
    }

    @GetMapping(value = "/preview", params = "design")
    public ResponseEntity<byte[]> preview(@RequestParam String design,
                                          @RequestParam(defaultValue = "Mg Aung Aung (Sample)") String name,
                                          @RequestParam(defaultValue = "true") boolean photo) {
        StudentCard sample = new StudentCard("DEMO", name, "SK-0000", "KG", "2026-2027",
                "00000000-0000-4000-8000-000000000000", photo ? SampleImages.portrait() : null);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"preview.pdf\"")
                .body(cards.renderPdf(design, sample));
    }
}
