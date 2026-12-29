package com.autoqa.studio.execution.multimodal;

import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class VisualDiffEngine {

    public record VisualDiffOutcome(double diffPercent, boolean passed, String diffImagePath) {}

    public VisualDiffOutcome compare(Path baselinePath, Path actualPath, Path diffOutputPath, double thresholdPercent) {
        try {
            BufferedImage baseImg = ImageIO.read(baselinePath.toFile());
            BufferedImage actImg = ImageIO.read(actualPath.toFile());
            int width = Math.max(baseImg.getWidth(), actImg.getWidth());
            int height = Math.max(baseImg.getHeight(), actImg.getHeight());
            BufferedImage diffImg = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);

            long diffPixels = 0;
            long totalPixels = (long) width * height;
            int highlight = new Color(239, 68, 68, 220).getRGB();

            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    boolean inBase = x < baseImg.getWidth() && y < baseImg.getHeight();
                    boolean inAct = x < actImg.getWidth() && y < actImg.getHeight();
                    if (!inBase || !inAct || baseImg.getRGB(x, y) != actImg.getRGB(x, y)) {
                        diffPixels++;
                        diffImg.setRGB(x, y, highlight);
                    } else {
                        diffImg.setRGB(x, y, actImg.getRGB(x, y));
                    }
                }
            }

            double pct = totalPixels == 0 ? 0.0 : (diffPixels * 100.0) / totalPixels;
            if (diffOutputPath.getParent() != null) {
                Files.createDirectories(diffOutputPath.getParent());
            }
            ImageIO.write(diffImg, "png", diffOutputPath.toFile());
            return new VisualDiffOutcome(Math.round(pct * 1000.0) / 1000.0, pct <= thresholdPercent, diffOutputPath.toString());
        } catch (Exception ex) {
            throw new IllegalStateException("Visual diff comparison failed: " + ex.getMessage(), ex);
        }
    }
}
