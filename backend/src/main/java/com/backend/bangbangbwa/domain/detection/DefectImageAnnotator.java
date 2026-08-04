package com.backend.bangbangbwa.domain.detection;

import com.backend.bangbangbwa.domain.detection.entity.Defect;
import com.backend.bangbangbwa.domain.detection.entity.DefectType;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

/**
 * 하자 검출 캡처 이미지 위에 defect 바운딩 박스를 그려 주는 유틸리티.
 *
 * <p>DB에 저장된 정규화 bbox 좌표(YOLO: 중심 x, y, 너비, 높이 / 0~1)를 픽셀 좌표로
 * 변환해 사각형과 라벨을 렌더링합니다. 원본은 변경하지 않고 새 이미지 바이트를 반환하며,
 * 리뷰 화면 썸네일 용도이므로 가로 폭을 제한해 축소합니다.
 */
@Component
public class DefectImageAnnotator {

    private static final int MAX_WIDTH = 1024;
    private static final int LABEL_PADDING = 6;

    private static final Color MOLD_COLOR = new Color(0xF9, 0x73, 0x16);
    private static final Color WALLPAPER_COLOR = new Color(0x22, 0x63, 0xEB);
    private static final Color DEFAULT_COLOR = new Color(0xEF, 0x44, 0x44);

    /**
     * 원본 이미지 바이트에 defect bbox를 그려 JPEG 바이트로 반환합니다.
     *
     * @param imageBytes 원본 이미지 바이트
     * @param defects    해당 캡처의 하자 목록(정규화 bbox 포함)
     * @return bbox가 그려진 JPEG 바이트
     * @throws IOException 이미지 디코딩/인코딩 실패 시
     */
    public byte[] annotate(byte[] imageBytes, List<Defect> defects)
            throws IOException {
        BufferedImage source =
                ImageIO.read(new ByteArrayInputStream(imageBytes));
        if (source == null) {
            throw new IOException("이미지를 디코딩할 수 없습니다.");
        }

        int width = source.getWidth();
        int height = source.getHeight();

        BufferedImage canvas =
                new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = canvas.createGraphics();
        g.drawImage(source, 0, 0, null);
        g.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );
        g.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON
        );

        float strokeWidth = Math.max(2f, width / 300f);
        g.setStroke(new BasicStroke(strokeWidth));
        int fontSize = Math.max(14, width / 45);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, fontSize));
        FontMetrics fm = g.getFontMetrics();
        int textHeight = fm.getHeight();

        for (Defect defect : defects) {
            if (defect.getBboxXCenter() == null
                    || defect.getBboxYCenter() == null
                    || defect.getBboxWidth() == null
                    || defect.getBboxHeight() == null) {
                continue;
            }

            double boxWidth = defect.getBboxWidth() * width;
            double boxHeight = defect.getBboxHeight() * height;
            int x = (int) Math.round(
                    defect.getBboxXCenter() * width - boxWidth / 2
            );
            int y = (int) Math.round(
                    defect.getBboxYCenter() * height - boxHeight / 2
            );
            int w = (int) Math.round(boxWidth);
            int h = (int) Math.round(boxHeight);

            x = clamp(x, 0, width - 1);
            y = clamp(y, 0, height - 1);
            w = clamp(w, 1, width - x);
            h = clamp(h, 1, height - y);

            Color color = colorFor(defect.getType());
            g.setColor(color);
            g.drawRect(x, y, w, h);

            String label = labelFor(defect);
            int textWidth = fm.stringWidth(label);
            int labelTop = (y - textHeight >= 0) ? y - textHeight : y;

            g.setColor(color);
            g.fillRect(x, labelTop, textWidth + LABEL_PADDING * 2, textHeight);
            g.setColor(Color.WHITE);
            g.drawString(label, x + LABEL_PADDING, labelTop + fm.getAscent());
        }
        g.dispose();

        BufferedImage output = downscale(canvas, MAX_WIDTH);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        if (!ImageIO.write(output, "jpg", out)) {
            throw new IOException("이미지를 인코딩할 수 없습니다.");
        }
        return out.toByteArray();
    }

    private BufferedImage downscale(BufferedImage image, int maxWidth) {
        int width = image.getWidth();
        if (width <= maxWidth) {
            return image;
        }
        int targetWidth = maxWidth;
        int targetHeight = (int) Math.round(
                image.getHeight() * (maxWidth / (double) width)
        );
        BufferedImage scaled = new BufferedImage(
                targetWidth,
                targetHeight,
                BufferedImage.TYPE_INT_RGB
        );
        Graphics2D g = scaled.createGraphics();
        g.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR
        );
        g.drawImage(image, 0, 0, targetWidth, targetHeight, null);
        g.dispose();
        return scaled;
    }

    private Color colorFor(DefectType type) {
        if (type == DefectType.MOLD) {
            return MOLD_COLOR;
        }
        if (type == DefectType.WALLPAPER_DAMAGE) {
            return WALLPAPER_COLOR;
        }
        return DEFAULT_COLOR;
    }

    private String labelFor(Defect defect) {
        String name = typeName(defect.getType());
        Double confidence = defect.getConfidence();
        if (confidence == null) {
            return name;
        }
        return String.format(
                "%s %d%%",
                name,
                Math.round(confidence * 100)
        );
    }

    private String typeName(DefectType type) {
        if (type == DefectType.MOLD) {
            return "곰팡이";
        }
        if (type == DefectType.WALLPAPER_DAMAGE) {
            return "벽지 손상";
        }
        return "하자";
    }

    private int clamp(int value, int min, int max) {
        if (max < min) {
            return min;
        }
        return Math.max(min, Math.min(value, max));
    }
}
