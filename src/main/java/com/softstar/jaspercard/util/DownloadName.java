package com.softstar.jaspercard.util;

import java.nio.charset.StandardCharsets;

/**
 * The Content-Disposition header for a download, written so that whatever
 * saves the file saves it under a name that ends the way the file does.
 * <p>
 * A name can hold Myanmar characters, so the real name travels as
 * {@code filename*} in UTF-8 (RFC 5987), which is what browsers read: a
 * download from the portal is saved under it.
 * <p>
 * {@code filename} is for clients that read only that. Spring's own header
 * put the name there MIME-encoded, {@code "=?UTF-8?Q?Aye_Aye_-_ACADEMIC_PROGRESS.pdf?="},
 * and a client that took it as it stood, Postman's "Save response to file"
 * among them, saved the file under that: no .pdf on the end, so the Mac did
 * not know what opens it. Here {@code filename} is the same name with
 * anything outside plain ASCII replaced, so it still reads and still ends in
 * .pdf, .xlsx or .zip.
 */
public final class DownloadName {

    private static final char[] HEX = "0123456789ABCDEF".toCharArray();

    private DownloadName() {
    }

    /** The header value that offers the file as a download named {@code fileName}. */
    public static String attachment(String fileName) {
        return "attachment; filename=\"" + plain(fileName) + "\"; filename*=UTF-8''" + encoded(fileName);
    }

    /**
     * The name in printable ASCII. Each run of other characters becomes one
     * underscore, so a Myanmar word stands as a single mark rather than a row
     * of them; a quote or backslash would end or bend the quoted string, so
     * it goes too.
     */
    static String plain(String fileName) {
        StringBuilder out = new StringBuilder(fileName.length());
        boolean replacing = false;
        for (int i = 0; i < fileName.length(); i++) {
            char c = fileName.charAt(i);
            if (c >= 0x20 && c < 0x7F && c != '"' && c != '\\') {
                out.append(c);
                replacing = false;
            } else if (!replacing) {
                out.append('_');
                replacing = true;
            }
        }
        return out.toString();
    }

    /** RFC 5987: the UTF-8 bytes, each percent-encoded unless it is an attr-char. */
    static String encoded(String fileName) {
        StringBuilder out = new StringBuilder(fileName.length() * 3);
        for (byte b : fileName.getBytes(StandardCharsets.UTF_8)) {
            int c = b & 0xFF;
            if (isAttrChar(c)) {
                out.append((char) c);
            } else {
                out.append('%').append(HEX[c >> 4]).append(HEX[c & 0x0F]);
            }
        }
        return out.toString();
    }

    private static boolean isAttrChar(int c) {
        return (c >= '0' && c <= '9') || (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                || "!#$&+-.^_`|~".indexOf(c) >= 0;
    }
}
