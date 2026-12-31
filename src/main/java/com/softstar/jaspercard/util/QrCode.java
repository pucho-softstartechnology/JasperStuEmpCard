package com.softstar.jaspercard.util;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.awt.image.BufferedImage;
import java.util.Map;

/** Draws a text as a QR code. */
public final class QrCode {

    /** Pixels per module: whole modules, so the edges stay sharp in print. */
    private static final int MODULE_PIXELS = 12;

    private QrCode() {
    }

    /**
     * The code as a PNG, or null when there is nothing to encode. It has no white
     * margin of its own: the card's white ground around it serves as one.
     */
    public static byte[] png(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            // Size 0 asks for one pixel per module
            BitMatrix modules = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, Map.of(
                    EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M,
                    EncodeHintType.CHARACTER_SET, "UTF-8",
                    EncodeHintType.MARGIN, 0));
            int size = modules.getWidth() * MODULE_PIXELS;
            BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_BYTE_BINARY);
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    boolean dark = modules.get(x / MODULE_PIXELS, y / MODULE_PIXELS);
                    image.setRGB(x, y, dark ? 0xFF000000 : 0xFFFFFFFF);
                }
            }
            return Images.png(image);
        } catch (WriterException e) {
            throw new IllegalStateException("The QR code could not be drawn: " + e.getMessage(), e);
        }
    }
}
