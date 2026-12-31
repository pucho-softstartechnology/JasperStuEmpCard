package com.softstar.jaspercard.service;

import com.softstar.jaspercard.dto.StudentCard;
import com.softstar.jaspercard.repository.StudentCardRepository;
import com.softstar.jaspercard.repository.StudentCardRepository.StudentRow;
import com.softstar.jaspercard.util.CardFileName;
import com.softstar.jaspercard.util.NameFormatter;
import com.softstar.jaspercard.util.QrCode;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Gathers what a student's card prints and makes the PDF: the front, then the back. */
@Service
public class StudentCardService {

    /** The shape of the photo box in the designs, in points. */
    private static final int PHOTO_WIDTH = 95;
    private static final int PHOTO_HEIGHT = 83;

    private final StudentCardRepository students;
    private final LiferayImageClient images;
    private final CardDesigns designs;
    private final JasperPdfService pdf;

    public StudentCardService(StudentCardRepository students, LiferayImageClient images,
                              CardDesigns designs, JasperPdfService pdf) {
        this.students = students;
        this.images = images;
        this.designs = designs;
        this.pdf = pdf;
    }

    public List<String> designs() {
        return designs.codes(CardKind.STUDENT);
    }

    public String designFor(long schoolId, String requested) {
        return designs.choose(CardKind.STUDENT, schoolId, requested);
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
        TemplateStore.Sides sides = designs.sides(CardKind.STUDENT, design);
        return pdf.render(List.of(
                new JasperPdfService.Side(sides.front(), frontParameters(card)),
                new JasperPdfService.Side(sides.back(), backParameters(card))));
    }

    private Map<String, Object> frontParameters(StudentCard card) {
        Map<String, Object> p = new HashMap<>();
        p.put("imagesDir", designs.imagesDirectory());
        p.put("photo", CardPictures.photo(card.photo(), PHOTO_WIDTH, PHOTO_HEIGHT,
                "student " + card.registrationId()));
        p.put("studentName", card.name());
        p.put("registrationId", card.registrationId());
        p.put("gradeName", card.gradeName());
        p.put("academicYear", card.academicYear());
        return p;
    }

    private Map<String, Object> backParameters(StudentCard card) {
        Map<String, Object> p = new HashMap<>();
        p.put("imagesDir", designs.imagesDirectory());
        p.put("qrCode", CardPictures.stream(QrCode.png(card.qrValue())));
        return p;
    }

    /**
     * Named the way the school's present card files are:
     * {schoolCode}_SC_g{grade}_{studentId}_{name}_{yyMMddHHmmss}.pdf
     */
    public String fileName(StudentCard card, LocalDateTime now) {
        return CardFileName.of(now, card.schoolCode(), "SC", "g" + (card.gradeName() == null ? "" : card.gradeName()),
                card.registrationId(), card.name());
    }
}
