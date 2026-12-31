package com.softstar.jaspercard.demo;

import com.softstar.jaspercard.util.Images;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** A stand-in photo for the preview's made-up student. */
final class SampleImages {

    private SampleImages() {
    }

    /** A drawn head and shoulders, 3:4 like the photos schools upload. */
    static byte[] portrait() {
        BufferedImage image = new BufferedImage(720, 960, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0xDDE4E8));
        g.fillRect(0, 0, 720, 960);
        g.setColor(new Color(0x8A97A6));
        g.fillOval(250, 230, 220, 270);
        g.fillRoundRect(130, 560, 460, 500, 260, 260);
        g.dispose();
        return Images.png(image);
    }
}
