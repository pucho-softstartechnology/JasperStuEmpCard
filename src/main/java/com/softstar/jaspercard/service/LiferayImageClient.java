package com.softstar.jaspercard.service;

import com.softstar.jaspercard.config.CardProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fetches images from Liferay over HTTP, with an Authorization header when one
 * is configured.
 * <p>
 * An image is kept for a short, configurable time, so a replaced photo is picked
 * up without a restart. A failed fetch is kept as well, so a missing image is not
 * asked for again and again. Expired entries are dropped, because every student
 * has a photo of their own and the cache would otherwise only grow.
 */
@Service
public class LiferayImageClient {

    private static final Logger log = LoggerFactory.getLogger(LiferayImageClient.class);

    private record Entry(byte[] bytes, Instant expiresAt) {
    }

    private final URI baseUrl;
    private final String authHeader;
    private final Duration ttl;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private final Map<String, Entry> cache = new ConcurrentHashMap<>();

    public LiferayImageClient(CardProperties props) {
        this.baseUrl = URI.create(props.liferayBaseUrlOrDefault());
        this.authHeader = props.liferayAuthHeaderOrEmpty();
        this.ttl = Duration.ofMinutes(props.imageCacheTtlMinutesOrDefault());
    }

    /** Image bytes for a path on the Liferay server, or null if unavailable. */
    public byte[] fetch(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        Instant now = Instant.now();
        Entry entry = cache.get(path);
        if (entry == null || now.isAfter(entry.expiresAt())) {
            cache.values().removeIf(old -> now.isAfter(old.expiresAt()));
            entry = new Entry(download(path), now.plus(ttl));
            cache.put(path, entry);
        }
        return entry.bytes();
    }

    /** Never throws: returns null unless the response is a real image. */
    private byte[] download(String path) {
        try {
            HttpRequest.Builder request = HttpRequest.newBuilder(toUri(path))
                    .timeout(Duration.ofSeconds(10))
                    .GET();
            if (!authHeader.isEmpty()) {
                request.header("Authorization", authHeader);
            }
            HttpResponse<byte[]> response = http.send(request.build(), HttpResponse.BodyHandlers.ofByteArray());
            String type = response.headers().firstValue("content-type").orElse("");
            if (response.statusCode() == 200 && response.body().length > 0 && type.startsWith("image/")) {
                return response.body();
            }
            // a login redirect ends at an HTML page, not an image
            log.warn("Image {} not usable (HTTP {}, type {})", path, response.statusCode(),
                    type.isEmpty() ? "?" : type);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Image {} not fetched: interrupted", path);
        } catch (Exception e) {
            log.warn("Image {} not fetched: {}", path, e.toString());
        }
        return null;
    }

    /** Encodes document titles, which can hold spaces and Myanmar text. */
    private URI toUri(String path) throws URISyntaxException {
        return new URI(new URI(baseUrl.getScheme(), baseUrl.getAuthority(), path, null, null).toASCIIString());
    }
}
