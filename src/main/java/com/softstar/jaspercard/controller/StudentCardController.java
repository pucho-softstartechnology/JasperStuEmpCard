package com.softstar.jaspercard.controller;

import com.softstar.jaspercard.dto.StudentCard;
import com.softstar.jaspercard.service.StudentCardService;
import com.softstar.jaspercard.util.DownloadName;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Student ID cards:
 * <p>
 *  GET /api/student-cards/designs                                        -the design codes
 *  GET /api/student-cards/{studentId}/download?schoolId=.&amp;batchId=.  -one card as a PDF, front then back
 */
@RestController
@RequestMapping("/api/student-cards")
public class StudentCardController {

    private static final Logger log = LoggerFactory.getLogger(StudentCardController.class);

    private final StudentCardService cards;

    public StudentCardController(StudentCardService cards) {
        this.cards = cards;
    }

    @GetMapping("/designs")
    public Map<String, List<String>> designs() {
        return Map.of("designs", cards.designs());
    }

    /** @param design leave out for the design the school is set to */
    // No produces = application/pdf: a failure is answered as a page or JSON, and
    // a pinned type would turn that into a bare 406.
    @GetMapping("/{studentId}/download")
    public ResponseEntity<byte[]> download(@PathVariable long studentId,
                                           @RequestParam long schoolId,
                                           @RequestParam long batchId,
                                           @RequestParam(required = false) String design) {
        long startedAt = System.currentTimeMillis();
        String code = cards.designFor(schoolId, design);
        StudentCard card = cards.card(schoolId, batchId, studentId);
        byte[] pdf = cards.renderPdf(code, card);
        // By id only: names stay out of the log file
        log.info("Student card downloaded: school={} batch={} student={} design={} photo={} size={}KB in {}ms",
                schoolId, batchId, studentId, code, card.photo() == null ? "none" : "yes",
                pdf.length / 1024, System.currentTimeMillis() - startedAt);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        DownloadName.attachment(cards.fileName(card, LocalDateTime.now())))
                .body(pdf);
    }
}
