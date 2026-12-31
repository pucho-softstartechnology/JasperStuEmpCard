package com.softstar.jaspercard.util;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/** Picture work the designs cannot do themselves. */
public final class Images {

    /**
     * How much of what is cut off a tall photo comes off the top. In a portrait
     * the face sits above the middle, so less is taken there than below.
     */
    private static final double CUT_FROM_TOP = 0.25;

    private Images() {
    }

    /**
     * The photo cut to the shape width:height, never stretched, and no wider than
     * maxPixels so that a phone photo does not add megabytes to every card.
     *
     * @return a PNG, or null when the bytes are not a picture Java can read
     */
    public static byte[] cropTo(byte[] photo, int width, int height, int maxPixels) {
        BufferedImage source;
        try {
            source = photo == null ? null : ImageIO.read(new ByteArrayInputStream(photo));
        } catch (IOException e) {
            return null;
        }
        if (source == null) {
            return null;
        }
        int cutWidth = source.getWidth();
        int cutHeight = (int) Math.round((double) cutWidth * height / width);
        if (cutHeight > source.getHeight()) {
            cutHeight = source.getHeight();
            cutWidth = (int) Math.round((double) cutHeight * width / height);
        }
        cutWidth = Math.max(1, Math.min(cutWidth, source.getWidth()));
        cutHeight = Math.max(1, cutHeight);
        int left = (source.getWidth() - cutWidth) / 2;
        int top = (int) Math.round((source.getHeight() - cutHeight) * CUT_FROM_TOP);

        BufferedImage cut = source.getSubimage(left, top, cutWidth, cutHeight);
        // Halve first: shrinking a large photo in one step leaves jagged edges
        while (cut.getWidth() > maxPixels * 2) {
            cut = draw(cut, cut.getWidth() / 2, Math.max(1, cut.getHeight() / 2));
        }
        int finalWidth = Math.min(cut.getWidth(), maxPixels);
        int finalHeight = Math.max(1, (int) Math.round((double) finalWidth * height / width));
        return png(draw(cut, finalWidth, finalHeight));
    }

    private static BufferedImage draw(BufferedImage source, int width, int height) {
        BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = target.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        // A transparent photo would otherwise come out on black
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);
        g.drawImage(source, 0, 0, width, height, null);
        g.dispose();
        return target;
    }

    public static byte[] png(BufferedImage image) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ImageIO.write(image, "png", bytes);
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("A picture could not be written: " + e.getMessage(), e);
        }
    }
}
