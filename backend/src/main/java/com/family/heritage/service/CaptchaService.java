package com.family.heritage.service;

import com.family.heritage.common.ResultCode;
import com.family.heritage.exception.BizException;
import com.family.heritage.vo.CaptchaVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 图形验证码服务（替代短信验证码）
 * - 5 位数字+英文（剔除 0/O、1/I/l 等易混淆字符），前端渲染 PNG
 * - 5 分钟有效、一次性：无论校验成败，验证即失效，防止重放/爆破
 * - 仅存内存：单机足够，失效成本只是刷新一张图片
 */
@Slf4j
@Service
public class CaptchaService {

    private static final String CHARS = "23456789ABCDEFGHJKMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz";
    private static final int CODE_LENGTH = 5;
    private static final int WIDTH = 120;
    private static final int HEIGHT = 40;
    private static final long TTL_MS = 5 * 60_000L;

    private final SecureRandom random = new SecureRandom();
    private final Map<String, Entry> store = new ConcurrentHashMap<>();

    /** 验证码记录（存哈希，不存明文） */
    private record Entry(String codeHash, long expireAt) {
    }

    /** 生成验证码 */
    public CaptchaVO generate() {
        cleanup();
        StringBuilder code = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }
        String captchaId = UUID.randomUUID().toString().replace("-", "");
        store.put(captchaId, new Entry(hash(code.toString()), System.currentTimeMillis() + TTL_MS));
        return new CaptchaVO(captchaId, draw(code.toString()));
    }

    /** 校验（一次性） */
    public void verify(String captchaId, String code) {
        if (captchaId == null || code == null || code.isBlank()) {
            throw new BizException(ResultCode.CODE_ERROR);
        }
        Entry entry = store.remove(captchaId.trim());
        if (entry == null || entry.expireAt() < System.currentTimeMillis()
                || !entry.codeHash().equals(hash(code.trim()))) {
            throw new BizException(ResultCode.CODE_ERROR);
        }
    }

    /** 惰性清理过期验证码 */
    private synchronized void cleanup() {
        if (store.size() < 512) {
            return;
        }
        long now = System.currentTimeMillis();
        store.entrySet().removeIf(e -> e.getValue().expireAt() < now);
    }

    private String hash(String code) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(code.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    /** 绘制验证码 PNG（干扰线 + 噪点 + 随机颜色/旋转），返回 data URI */
    private String draw(String code) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(245, 246, 248));
            g.fillRect(0, 0, WIDTH, HEIGHT);
            // 干扰线
            for (int i = 0; i < 5; i++) {
                g.setColor(randomColor(160, 220));
                g.setStroke(new BasicStroke(1.2f));
                g.drawLine(random.nextInt(WIDTH), random.nextInt(HEIGHT),
                        random.nextInt(WIDTH), random.nextInt(HEIGHT));
            }
            // 逐字符：随机颜色 + 上下抖动 + 轻微旋转
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
            FontMetrics fm = g.getFontMetrics();
            int charWidth = (WIDTH - 16) / CODE_LENGTH;
            for (int i = 0; i < CODE_LENGTH; i++) {
                String ch = String.valueOf(code.charAt(i));
                g.setColor(randomColor(30, 130));
                double rotate = (random.nextDouble() - 0.5) * 0.6;
                int x = 8 + i * charWidth;
                int y = (HEIGHT - fm.getHeight()) / 2 + fm.getAscent() + (random.nextInt(9) - 4);
                g.rotate(rotate, x + charWidth / 2.0, HEIGHT / 2.0);
                g.drawString(ch, x, y);
                g.rotate(-rotate, x + charWidth / 2.0, HEIGHT / 2.0);
            }
            // 噪点
            for (int i = 0; i < 30; i++) {
                g.setColor(randomColor(100, 230));
                g.fillRect(random.nextInt(WIDTH), random.nextInt(HEIGHT), 1, 1);
            }
        } finally {
            g.dispose();
        }
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", out);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (java.io.IOException e) {
            throw new IllegalStateException("生成验证码图片失败", e);
        }
    }

    private Color randomColor(int min, int max) {
        return new Color(min + random.nextInt(max - min),
                min + random.nextInt(max - min),
                min + random.nextInt(max - min));
    }
}
