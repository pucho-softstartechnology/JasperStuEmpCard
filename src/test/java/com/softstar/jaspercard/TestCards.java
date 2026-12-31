package com.softstar.jaspercard;

import com.softstar.jaspercard.config.CardProperties;
import com.softstar.jaspercard.util.Images;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.Map;

/** Settings and pictures the tests share. */
public final class TestCards {

    private TestCards() {
    }

    public static CardProperties properties(Path templates, Map<Long, String> studentDesigns,
                                            Map<Long, String> employeeDesigns) {
        return new CardProperties(templates.toString(), studentDesigns, employeeDesigns,
                "http://localhost:8080", 10, "", "", "", "");
    }

    public static byte[] picture(int width, int height, Color color) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                image.setRGB(x, y, color.getRGB());
            }
        }
        return Images.png(image);
    }
}
