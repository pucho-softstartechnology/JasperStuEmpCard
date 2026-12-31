package com.softstar.jaspercard.util;

import com.softstar.jaspercard.TestCards;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ImagesTest {

    @Test
    void aTallPhotoIsCutToTheBoxAndNotStretched() throws IOException {
        // A 200 x 200 square in the middle of a 3:4 photo has to stay a square
        BufferedImage photo = new BufferedImage(600, 800, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = photo.createGraphics();
        g.setColor(Color.RED);
        g.fillRect(200, 300, 200, 200);
        g.dispose();

        BufferedImage cut = read(Images.cropTo(Images.png(photo), 95, 83, 600));

        assertEquals(600, cut.getWidth());
        assertEquals(524, cut.getHeight());
        int wide = 0;
        int tall = 0;
        for (int x = 0; x < cut.getWidth(); x++) {
            wide += new Color(cut.getRGB(x, cut.getHeight() / 2)).getRed() > 128 ? 1 : 0;
        }
        for (int y = 0; y < cut.getHeight(); y++) {
            tall += new Color(cut.getRGB(300, y)).getRed() > 128 ? 1 : 0;
        }
        assertEquals(200, wide);
        assertEquals(200, tall);
    }

    @Test
    void aWidePhotoIsCutAtTheSides() throws IOException {
        BufferedImage cut = read(Images.cropTo(TestCards.picture(900, 300, Color.BLUE), 100, 100, 600));
        assertEquals(300, cut.getWidth());
        assertEquals(300, cut.getHeight());
    }

    @Test
    void aLargePhotoIsMadeSmaller() throws IOException {
        BufferedImage cut = read(Images.cropTo(TestCards.picture(3000, 4000, Color.BLUE), 95, 83, 600));
        assertEquals(600, cut.getWidth());
        assertEquals(524, cut.getHeight());
    }

    @Test
    void whatIsNotAPictureGivesNothing() {
        assertNull(Images.cropTo(null, 95, 83, 600));
        assertNull(Images.cropTo("<html>login</html>".getBytes(), 95, 83, 600));
    }

    private static BufferedImage read(byte[] png) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(png));
    }
}
