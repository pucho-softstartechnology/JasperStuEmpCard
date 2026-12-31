package com.softstar.jaspercard.service;

import com.softstar.jaspercard.util.Images;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

/** Pictures in the form the designs take them. */
final class CardPictures {

    private static final Logger log = LoggerFactory.getLogger(CardPictures.class);

    /** Wider than any photo box needs at the 300 dots per inch of a card printer. */
    private static final int PHOTO_MAX_PIXELS = 600;

    private CardPictures() {
    }

    /**
     * The photo cut to the shape of the design's box, or null when there is none.
     *
     * @param who names the person in the log when the photo cannot be read
     */
    static InputStream photo(byte[] photo, int width, int height, String who) {
        byte[] cropped = Images.cropTo(photo, width, height, PHOTO_MAX_PIXELS);
        if (cropped == null && photo != null) {
            log.warn("The photo of {} is not a picture this service can read; printed without it", who);
        }
        return stream(cropped);
    }

    static InputStream stream(byte[] bytes) {
        return bytes == null ? null : new ByteArrayInputStream(bytes);
    }
}
