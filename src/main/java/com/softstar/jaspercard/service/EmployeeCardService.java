package com.softstar.jaspercard.service;

import com.softstar.jaspercard.dto.EmployeeCard;
import com.softstar.jaspercard.repository.EmployeeCardRepository;
import com.softstar.jaspercard.repository.EmployeeCardRepository.EmployeeRow;
import com.softstar.jaspercard.util.CardFileName;
import com.softstar.jaspercard.util.NameFormatter;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Gathers what an employee's card prints and makes the PDF: the front, then the back. */
@Service
public class EmployeeCardService {

    /** The shape of the photo box in the designs, in points: 3:4. */
    private static final int PHOTO_WIDTH = 51;
    private static final int PHOTO_HEIGHT = 68;

    private final EmployeeCardRepository employees;
    private final LiferayImageClient images;
    private final CardDesigns designs;
    private final JasperPdfService pdf;

    public EmployeeCardService(EmployeeCardRepository employees, LiferayImageClient images,
                               CardDesigns designs, JasperPdfService pdf) {
        this.employees = employees;
        this.images = images;
        this.designs = designs;
        this.pdf = pdf;
    }

    public List<String> designs() {
        return designs.codes(CardKind.EMPLOYEE);
    }

    public String designFor(long schoolId, String requested) {
        return designs.choose(CardKind.EMPLOYEE, schoolId, requested);
    }

    public EmployeeCard card(long schoolId, long employeeId) {
        EmployeeRow row = employees.employee(schoolId, employeeId)
                .orElseThrow(() -> new CardProblemException(HttpStatus.NOT_FOUND,
                        "Employee " + employeeId + " is not an active employee of school " + schoolId + ".",
                        "Check schoolId and employeeId against the database this service is pointed at. The "
                                + "employee has to be active and a member of the school's site."));
        byte[] photo = employees.photoPath(employeeId).map(images::fetch).orElse(null);
        return new EmployeeCard(row.schoolCode(), NameFormatter.formatForReport(row.fullName()), row.code(),
                row.nrc(), row.jobTitle(), row.email(), photo);
    }

    /** @param design one of {@link #designs()} */
    public byte[] renderPdf(String design, EmployeeCard card) {
        TemplateStore.Sides sides = designs.sides(CardKind.EMPLOYEE, design);
        return pdf.render(List.of(
                new JasperPdfService.Side(sides.front(), frontParameters(card)),
                new JasperPdfService.Side(sides.back(), Map.of("imagesDir", designs.imagesDirectory()))));
    }

    private Map<String, Object> frontParameters(EmployeeCard card) {
        Map<String, Object> p = new HashMap<>();
        p.put("imagesDir", designs.imagesDirectory());
        p.put("photo", CardPictures.photo(card.photo(), PHOTO_WIDTH, PHOTO_HEIGHT, "employee " + card.code()));
        p.put("employeeName", card.name());
        p.put("employeeCode", card.code());
        p.put("nrc", card.nrc());
        p.put("position", card.position());
        p.put("email", card.email());
        return p;
    }

    /** {schoolCode}_EC_{employeeId}_{name}_{yyMMddHHmmss}.pdf */
    public String fileName(EmployeeCard card, LocalDateTime now) {
        return CardFileName.of(now, card.schoolCode(), "EC", card.code(), card.name());
    }
}
