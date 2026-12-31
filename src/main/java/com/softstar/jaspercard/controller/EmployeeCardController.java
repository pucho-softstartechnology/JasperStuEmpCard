package com.softstar.jaspercard.controller;

import com.softstar.jaspercard.dto.EmployeeCard;
import com.softstar.jaspercard.service.EmployeeCardService;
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
 * Employee ID cards:
 * <p>
 *  GET /api/employee-cards/designs                            -the design codes
 *  GET /api/employee-cards/{employeeId}/download?schoolId=.   -one card as a PDF, front then back
 */
@RestController
@RequestMapping("/api/employee-cards")
public class EmployeeCardController {

    private static final Logger log = LoggerFactory.getLogger(EmployeeCardController.class);

    private final EmployeeCardService cards;

    public EmployeeCardController(EmployeeCardService cards) {
        this.cards = cards;
    }

    @GetMapping("/designs")
    public Map<String, List<String>> designs() {
        return Map.of("designs", cards.designs());
    }

    /** @param design leave out for the design the school is set to */
    // No produces = application/pdf: see StudentCardController
    @GetMapping("/{employeeId}/download")
    public ResponseEntity<byte[]> download(@PathVariable long employeeId,
                                           @RequestParam long schoolId,
                                           @RequestParam(required = false) String design) {
        long startedAt = System.currentTimeMillis();
        String code = cards.designFor(schoolId, design);
        EmployeeCard card = cards.card(schoolId, employeeId);
        byte[] pdf = cards.renderPdf(code, card);
        // By id only: names stay out of the log file
        log.info("Employee card downloaded: school={} employee={} design={} photo={} size={}KB in {}ms",
                schoolId, employeeId, code, card.photo() == null ? "none" : "yes",
                pdf.length / 1024, System.currentTimeMillis() - startedAt);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        DownloadName.attachment(cards.fileName(card, LocalDateTime.now())))
                .body(pdf);
    }
}
