package com.softstar.jaspercard.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.stream.Collectors;

/** File names in the form of the school's present card files: parts, then the time, joined by "_". */
public final class CardFileName {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyMMddHHmmss");

    private CardFileName() {
    }

    public static String of(LocalDateTime now, String... parts) {
        return Arrays.stream(parts).map(CardFileName::clean).collect(Collectors.joining("_"))
                + "_" + STAMP.format(now) + ".pdf";
    }

    /** Letters, digits, marks (Myanmar vowels) and hyphens; anything else is left out. */
    private static String clean(String text) {
        return text == null ? "" : text.replaceAll("[^\\p{L}\\p{M}\\p{N}-]", "");
    }
}
