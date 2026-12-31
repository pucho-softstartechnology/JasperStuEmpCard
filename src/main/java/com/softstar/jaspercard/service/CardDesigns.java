package com.softstar.jaspercard.service;

import com.softstar.jaspercard.config.CardProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/** Which design a card is printed with. */
@Service
public class CardDesigns {

    private final TemplateStore templates;
    private final Map<CardKind, Map<Long, String>> schoolDesigns;

    public CardDesigns(TemplateStore templates, CardProperties props) {
        this.templates = templates;
        this.schoolDesigns = Map.of(
                CardKind.STUDENT, props.studentDesigns(),
                CardKind.EMPLOYEE, props.employeeDesigns());
    }

    /** The designs a request may name. */
    public List<String> codes(CardKind kind) {
        return templates.designs(kind);
    }

    /**
     * The design to print: the one asked for, otherwise the one the school is set
     * to. There is no default, because a design carries one organisation's own
     * name and address.
     */
    public String choose(CardKind kind, long schoolId, String requested) {
        String code = requested == null || requested.isBlank()
                ? schoolDesigns.get(kind).get(schoolId) : requested.trim();
        if (code == null) {
            throw new CardProblemException(HttpStatus.CONFLICT,
                    "School " + schoolId + " has no " + kind.code() + " card design.",
                    "Set card." + kind.code() + "-designs." + schoolId + " in the service's application.yml, "
                            + "or add design=... to the link. Designs: " + codes(kind) + ".");
        }
        return requireKnown(kind, code);
    }

    /** Both sides, compiled. */
    public TemplateStore.Sides sides(CardKind kind, String code) {
        return templates.sides(kind, requireKnown(kind, code));
    }

    /** The folder the designs find their background pictures in. */
    public String imagesDirectory() {
        return templates.imagesDirectory().toString();
    }

    private String requireKnown(CardKind kind, String code) {
        if (!codes(kind).contains(code)) {
            throw new CardProblemException(HttpStatus.BAD_REQUEST,
                    "'" + code + "' is not a design this service has for the " + kind.code() + " card.",
                    "Designs: " + codes(kind) + ". A design is a pair of files in the templates folder, "
                            + kind.code() + "-<code>-front.jrxml and " + kind.code() + "-<code>-back.jrxml.");
        }
        return code;
    }
}
