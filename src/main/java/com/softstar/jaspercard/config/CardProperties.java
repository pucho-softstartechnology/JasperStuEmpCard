package com.softstar.jaspercard.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Map;

/** The {@code card.*} settings of application.yml. */
@ConfigurationProperties(prefix = "card")
public record CardProperties(
        String templateDir,
        Map<Long, String> studentDesigns,
        Map<Long, String> employeeDesigns,
        String liferayBaseUrl,
        long imageCacheTtlMinutes,
        String liferayAuthHeader,
        String liferayUsername,
        String liferayPassword,
        String apiKey) {

    public CardProperties {
        studentDesigns = studentDesigns == null ? Map.of() : Map.copyOf(studentDesigns);
        employeeDesigns = employeeDesigns == null ? Map.of() : Map.copyOf(employeeDesigns);
    }

    /** The folder the designs are read from; "templates" beside the service when not set. */
    public Path templateDirectory() {
        return Path.of(templateDir == null || templateDir.isBlank() ? "templates" : templateDir.trim());
    }

    /** Without a trailing slash, so a path can be put straight behind it. */
    public String liferayBaseUrlOrDefault() {
        String url = liferayBaseUrl == null || liferayBaseUrl.isBlank()
                ? "http://localhost:8080" : liferayBaseUrl.trim();
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    /** Falls back to 10 minutes when the property is absent or non-positive. */
    public long imageCacheTtlMinutesOrDefault() {
        return imageCacheTtlMinutes > 0 ? imageCacheTtlMinutes : 10;
    }

    /** Blank = auth disabled (local development). */
    public String apiKeyOrEmpty() {
        return apiKey == null ? "" : apiKey.trim();
    }

    /**
     * Authorization for image requests to Liferay: the whole header when one is
     * set, otherwise Basic auth from the user name and password, otherwise blank.
     */
    public String liferayAuthHeaderOrEmpty() {
        if (liferayAuthHeader != null && !liferayAuthHeader.isBlank()) {
            return liferayAuthHeader.trim();
        }
        if (liferayUsername == null || liferayUsername.isBlank() || liferayPassword == null) {
            return "";
        }
        return "Basic " + Base64.getEncoder().encodeToString(
                (liferayUsername.trim() + ":" + liferayPassword).getBytes(StandardCharsets.UTF_8));
    }
}
