package com.softstar.jaspercard.util;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class QrCodeTest {

    @Test
    void readsBackAsTheTextItWasMadeFrom() throws Exception {
        String text = "00000000-0000-4000-8000-00000000abcd";
        BufferedImage code = ImageIO.read(new ByteArrayInputStream(QrCode.png(text)));

        // Laid on white, as it is on the card
        int size = code.getWidth() + 100;
        BufferedImage card = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = card.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, size, size);
        g.drawImage(code, 50, 50, null);
        g.dispose();
        int[] pixels = card.getRGB(0, 0, size, size, null, 0, size);
        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(size, size, pixels)));

        assertEquals(text, new QRCodeReader().decode(bitmap).getText());
    }

    @Test
    void nothingToEncodeGivesNoCode() {
        assertNull(QrCode.png(null));
        assertNull(QrCode.png(" "));
    }
}
