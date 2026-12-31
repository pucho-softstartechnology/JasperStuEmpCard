package com.softstar.jaspercard.config;

import com.softstar.jaspercard.service.CardKind;
import com.softstar.jaspercard.service.TemplateStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Writes the settings in force to the log as the service comes up. They arrive
 * from several places (the packaged application.yml, one beside the jar,
 * environment variables), so "which one won" is otherwise guesswork.
 */
@Component
class StartupSummary {

    private static final Logger log = LoggerFactory.getLogger(StartupSummary.class);

    private final CardProperties properties;
    private final TemplateStore templates;
    private final String databaseUrl;

    StartupSummary(CardProperties properties, TemplateStore templates,
                   @Value("${spring.datasource.url:}") String databaseUrl) {
        this.properties = properties;
        this.templates = templates;
        this.databaseUrl = databaseUrl;
    }

    @EventListener(ApplicationReadyEvent.class)
    void logSettings() {
        logDesigns(CardKind.STUDENT, properties.studentDesigns());
        logDesigns(CardKind.EMPLOYEE, properties.employeeDesigns());
        log.debug("Database: {}", withoutQuery(databaseUrl));
        log.debug("Liferay: {} ({})", properties.liferayBaseUrlOrDefault(),
                properties.liferayAuthHeaderOrEmpty().isEmpty() ? "guest access" : "with Authorization");
        if (properties.apiKeyOrEmpty().isEmpty()) {
            log.warn("API key NOT SET: every request is accepted, and cards carry photos and "
                    + "personal details. Set card.api-key (CARD_API_KEY) or close the port to the outside.");
        }
    }

    private void logDesigns(CardKind kind, Map<Long, String> schoolDesigns) {
        List<String> designs = templates.designs(kind);
        if (designs.isEmpty()) {
            log.warn("No {} designs in {}. Set card.template-dir (CARD_TEMPLATE_DIR) to the folder that "
                    + "holds the .jrxml files.", kind.code(), templates.directory());
        } else {
            log.info("Designs for the {} card: {} from {}", kind.code(), designs, templates.directory());
        }
        schoolDesigns.forEach((schoolId, design) -> {
            if (!designs.contains(design)) {
                log.warn("School {} is set to {} design '{}', which is not in {}",
                        schoolId, kind.code(), design, templates.directory());
            }
        });
    }

    /** The datasource URL can carry a password in its query, which must not reach the log. */
    private static String withoutQuery(String url) {
        int query = url.indexOf('?');
        return query < 0 ? url : url.substring(0, query);
    }
}
