package com.softstar.jaspercard.util;

import java.util.ArrayList;
import java.util.List;

/**
 * Orders a mixed English/Myanmar full name, same logic as the ss-exam-portlet
 * NameFormatter: whichever script the name opens in leads, and the other
 * follows.
 *
 * <p>The two parts are handed over as one line. A card's name box wraps it
 * where it has to, so a name that fits stays on one line and only a long one
 * takes a second. Breaking it in two here, as the old JSP did with
 * &lt;br&gt;, cost every mixed name a second line whether it needed one or
 * not, and on a card whose box had room for one, the name did not print at
 * all.
 */
public final class NameFormatter {

    private NameFormatter() {
    }

    /** The name as a card prints it: one line, wrapped by the box if need be. */
    public static String formatForReport(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "";
        }
        return formatName(fullName).replaceAll(",\\s*", " ");
    }

    public static String formatName(String input) {
        String[] rawTokens = input.trim().split("\\s+");
        List<String> tokens = new ArrayList<>();

        // merge isolated "@" with the next token if that token is Myanmar
        for (int i = 0; i < rawTokens.length; i++) {
            String token = rawTokens[i];
            if (token.equals("@") && i + 1 < rawTokens.length
                    && containsMyanmarCharacters(rawTokens[i + 1])) {
                token = token + " " + rawTokens[i + 1];
                i++;
            }
            tokens.add(token);
        }

        List<String> englishTokens = new ArrayList<>();
        List<String> myanmarTokens = new ArrayList<>();
        for (String token : tokens) {
            if (containsMyanmarCharacters(token)) {
                myanmarTokens.add(token);
            } else {
                englishTokens.add(token);
            }
        }

        String englishPart = String.join(" ", englishTokens);
        String myanmarPart = String.join(" ", myanmarTokens);

        if (!tokens.isEmpty() && containsMyanmarCharacters(tokens.getFirst())) {
            return englishPart.isEmpty() ? myanmarPart : myanmarPart + ", " + englishPart;
        }
        return myanmarPart.isEmpty() ? englishPart : englishPart + ", " + myanmarPart;
    }

    public static boolean containsMyanmarCharacters(String text) {
        return text.matches(".*[\\u1000-\\u109F].*");
    }
}
