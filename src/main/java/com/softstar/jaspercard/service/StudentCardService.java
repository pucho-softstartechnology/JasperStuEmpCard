package com.softstar.jaspercard.service;

import com.softstar.jaspercard.config.CardProperties;
import com.softstar.jaspercard.dto.StudentCard;
import com.softstar.jaspercard.repository.StudentCardRepository;
import com.softstar.jaspercard.repository.StudentCardRepository.StudentRow;
import com.softstar.jaspercard.util.Images;
import com.softstar.jaspercard.util.NameFormatter;
import com.softstar.jaspercard.util.QrCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Gathers what a student's card prints and makes the PDF: the front, then the back. */
@Service
public class StudentCardService {

    private static final Logger log = LoggerFactory.getLogger(StudentCardService.class);

    /** The shape of the photo box in the designs, in points. */
    static final int PHOTO_WIDTH = 95;
    static final int PHOTO_HEIGHT = 83;

    /** About 450 dots per inch across the photo box: more than a card printer lays down. */
    private static final int PHOTO_MAX_PIXELS = 600;

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyMMddHHmmss");

    private final StudentCardRepository students;
    private final LiferayImageClient images;
    private final TemplateStore templates;
    private final JasperPdfService pdf;
    private final Map<Long, String> schoolDesigns;

    public StudentCardService(StudentCardRepository students, LiferayImageClient images,
                              TemplateStore templates, JasperPdfService pdf, CardProperties props) {
        this.students = students;
        this.images = images;
        this.templates = templates;
        this.pdf = pdf;
        this.schoolDesigns = props.studentDesigns();
    }

    /** The designs a request may name. */
    public List<String> designs() {
        return templates.studentDesigns();
    }

    /**
     * The design to print: the one asked for, otherwise the one the school is set
     * to. There is no default, because the design carries the school's own name
     * and address.
     */
    public String designFor(long schoolId, String requested) {
        String code = requested == null || requested.isBlank() ? schoolDesigns.get(schoolId) : requested.trim();
        if (code == null) {
            throw new CardProblemException(HttpStatus.CONFLICT,
                    "School " + schoolId + " has no student card design.",
                    "Set card.student-designs." + schoolId + " in the service's application.yml, or add "
                            + "design=... to the link. Designs: " + designs() + ".");
        }
        return requireKnown(code);
    }

    private String requireKnown(String code) {
        if (!designs().contains(code)) {
            throw new CardProblemException(HttpStatus.BAD_REQUEST,
                    "'" + code + "' is not a student card design this service has.",
                    "Designs: " + designs() + ". A design is a pair of files in the templates folder, "
                            + "student-<code>-front.jrxml and student-<code>-back.jrxml.");
        }
        return code;
    }

    public StudentCard card(long schoolId, long batchId, long studentId) {
        StudentRow row = students.student(schoolId, batchId, studentId)
                .orElseThrow(() -> new CardProblemException(HttpStatus.NOT_FOUND,
                        "Student " + studentId + " is not in class " + batchId + " of school " + schoolId + ".",
                        "Check schoolId, batchId and studentId against the database this service is pointed "
                                + "at. A student whose enrolment in the class was deactivated has no card."));
        byte[] photo = students.photoPath(studentId).map(images::fetch).orElse(null);
        return new StudentCard(row.schoolCode(), printedName(row), row.registrationId(), row.gradeName(),
                row.academicYear(), qrValue(row), photo);
    }

    /** The English name when the school has filled it in, otherwise the full name. */
    private static String printedName(StudentRow row) {
        return row.englishName() == null || row.englishName().isBlank()
                ? NameFormatter.formatForReport(row.fullName())
                : row.englishName().trim();
    }

    /**
     * What the QR code holds. The card the school prints today holds a UUID;
     * the student row's own uuid_ is the closest match in the database.
     * TODO confirm the column with the value on a printed card.
     */
    private static String qrValue(StudentRow row) {
        return row.uuid();
    }

    /** @param design one of {@link #designs()} */
    public byte[] renderPdf(String design, StudentCard card) {
        TemplateStore.Sides sides = templates.student(requireKnown(design));
        return pdf.render(List.of(
                new JasperPdfService.Side(sides.front(), frontParameters(card)),
                new JasperPdfService.Side(sides.back(), backParameters(card))));
    }

    private Map<String, Object> frontParameters(StudentCard card) {
        byte[] photo = Images.cropTo(card.photo(), PHOTO_WIDTH, PHOTO_HEIGHT, PHOTO_MAX_PIXELS);
        if (photo == null && card.photo() != null) {
            log.warn("The photo of student {} is not a picture this service can read; printed without it",
                    card.registrationId());
        }
        Map<String, Object> p = new HashMap<>();
        p.put("imagesDir", templates.imagesDirectory().toString());
        p.put("photo", stream(photo));
        p.put("studentName", card.name());
        p.put("registrationId", card.registrationId());
        p.put("gradeName", card.gradeName());
        p.put("academicYear", card.academicYear());
        return p;
    }

    private Map<String, Object> backParameters(StudentCard card) {
        Map<String, Object> p = new HashMap<>();
        p.put("imagesDir", templates.imagesDirectory().toString());
        p.put("qrCode", stream(QrCode.png(card.qrValue())));
        return p;
    }

    private static InputStream stream(byte[] bytes) {
        return bytes == null ? null : new ByteArrayInputStream(bytes);
    }

    /**
     * Named the way the school's present card files are:
     * {schoolCode}_SC_g{grade}_{studentId}_{name}_{yyMMddHHmmss}.pdf
     */
    public String fileName(StudentCard card, LocalDateTime now) {
        return String.join("_", part(card.schoolCode()), "SC", "g" + part(card.gradeName()),
                part(card.registrationId()), part(card.name()), STAMP.format(now)) + ".pdf";
    }

    /** Letters, digits, marks (Myanmar vowels) and hyphens; anything else is left out. */
    private static String part(String text) {
        return text == null ? "" : text.replaceAll("[^\\p{L}\\p{M}\\p{N}-]", "");
    }
}
