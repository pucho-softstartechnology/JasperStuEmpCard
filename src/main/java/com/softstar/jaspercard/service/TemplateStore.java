package com.softstar.jaspercard.service;

import com.softstar.jaspercard.config.CardProperties;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * Reads the .jrxml designs from the templates folder and compiles them. The jar
 * carries no copy, so the folder is the one place a design lives.
 * <p>
 * A design is compiled once and compiled again when its file's modified time or
 * size changes, so a layout edit takes effect on the next card without a
 * restart. When an edited file does not compile, the last version that did keeps
 * printing and the log says why.
 */
@Component
public class TemplateStore {

    private static final Logger log = LoggerFactory.getLogger(TemplateStore.class);

    private static final String STUDENT = "student-";
    private static final String FRONT = "-front.jrxml";
    private static final String BACK = "-back.jrxml";

    /** A compiled design, with what its file looked like when it was compiled. */
    private record Compiled(String signature, JasperReport report) {
    }

    /** The two sides of a card. */
    public record Sides(JasperReport front, JasperReport back) {
    }

    private final Path directory;
    private final Map<String, Compiled> cache = new ConcurrentHashMap<>();

    public TemplateStore(CardProperties props) {
        this.directory = props.templateDirectory().toAbsolutePath().normalize();
    }

    public Path directory() {
        return directory;
    }

    /** The folder the designs' background pictures are in. */
    public Path imagesDirectory() {
        return directory.resolve("images");
    }

    /** The student designs in the folder: those that have both a front and a back. */
    public List<String> studentDesigns() {
        try (Stream<Path> files = Files.list(directory)) {
            return files.map(file -> file.getFileName().toString())
                    .filter(name -> name.startsWith(STUDENT) && name.endsWith(FRONT))
                    .map(name -> name.substring(STUDENT.length(), name.length() - FRONT.length()))
                    .filter(code -> Files.isReadable(directory.resolve(STUDENT + code + BACK)))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            log.warn("The templates folder {} cannot be read: {}", directory, e.toString());
            return List.of();
        }
    }

    /** @param code one of {@link #studentDesigns()} */
    public Sides student(String code) {
        return new Sides(compiled(STUDENT + code + FRONT), compiled(STUDENT + code + BACK));
    }

    private JasperReport compiled(String fileName) {
        Path file = directory.resolve(fileName);
        String signature = signature(file);
        Compiled cached = cache.get(fileName);
        if (cached != null && cached.signature().equals(signature)) {
            return cached.report();
        }
        JasperReport report;
        try (InputStream in = Files.newInputStream(file)) {
            report = JasperCompileManager.compileReport(in);
            log.info("Design {} compiled", file);
        } catch (IOException | JRException | RuntimeException e) {
            if (cached == null) {
                throw new IllegalStateException("The design " + fileName + " cannot be used: " + e.getMessage(), e);
            }
            log.warn("Design {} does not compile ({}); printing the last version that did", file, e.getMessage());
            report = cached.report();
        }
        // Kept under the broken file's signature too, so it is not tried again until it is edited
        cache.put(fileName, new Compiled(signature, report));
        return report;
    }

    private static String signature(Path file) {
        try {
            return Files.getLastModifiedTime(file).toMillis() + ":" + Files.size(file);
        } catch (IOException e) {
            return "unreadable";
        }
    }
}
