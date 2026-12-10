package com.survivorauth.client;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Efeitos animados de fim de mundo por cima do fundo (menu e login): névoa à deriva, cinzas caindo,
 * brasas subindo, pulso do sol, relâmpago ocasional e um leve granulado. Tudo é calculado a partir do
 * relógio, sem estado, e pode ser desligado em config/survivorauth-client.toml (effects.apocalypse).
 */
final class Apocalypse {

    static void draw(GuiGraphics g, int w, int h) {
        long t = Util.getMillis();
        fog(g, w, h, t);
        sun(g, w, h, t);
        ash(g, w, h, t);
        embers(g, w, h, t);
        grain(g, w, h, t);
        lightning(g, w, h, t);
    }

    /** Pseudo-aleatório estável (0..1) para a partícula i e o "canal" k. */
    private static double rnd(int i, int k) {
        double x = Math.sin(i * 12.9898 + k * 78.233) * 43758.5453;
        return x - Math.floor(x);
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }

    /** Faixas de névoa subindo e descendo devagar, com opacidade pulsando. */
    private static void fog(GuiGraphics g, int w, int h, long t) {
        for (int i = 0; i < 4; i++) {
            double phase = t * (0.00006 + i * 0.00002) + i * 1.7;
            int bandH = (int) (h * (0.16 + 0.04 * i));
            int y = (int) (h * (0.48 + 0.1 * i) + Math.sin(phase) * h * 0.04) - bandH / 2;
            int a = (int) (0x14 + 0x0E * (Math.sin(phase * 1.3) * 0.5 + 0.5));
            int c = (a << 24) | 0x9AA0A0;
            g.fillGradient(0, y, w, y + bandH / 2, 0x00000000 | 0x9AA0A0, c);
            g.fillGradient(0, y + bandH / 2, w, y + bandH, c, 0x009AA0A0);
        }
    }

    /** Brilho quente do sol (aprox. posição do sol na imagem) pulsando de leve. */
    private static void sun(GuiGraphics g, int w, int h, long t) {
        int cx = (int) (w * 0.68), cy = (int) (h * 0.33);
        double pulse = 0.85 + 0.15 * Math.sin(t * 0.0013) + 0.05 * Math.sin(t * 0.0071);
        int base = (int) (Math.min(w, h) * 0.22 * pulse);
        for (int layer = 0; layer < 3; layer++) {
            int r = base - layer * base / 4;
            int a = 0x0C + layer * 0x07;
            int c = (a << 24) | 0xFFB060;
            for (int dy = -r; dy <= r; dy += 2) {
                int half = (int) Math.sqrt((double) r * r - (double) dy * dy);
                g.fill(cx - half, cy + dy, cx + half, cy + dy + 2, c);
            }
        }
    }

    /** Cinzas: partículas cinza caindo na diagonal, empurradas pelo vento. */
    private static void ash(GuiGraphics g, int w, int h, long t) {
        int n = Math.max(50, Math.min(140, w * h / 6000));
        double wind = 0.5 + 0.5 * Math.sin(t * 0.00025);
        for (int i = 0; i < n; i++) {
            double speed = 0.000028 + rnd(i, 1) * 0.00005;
            double y = frac(rnd(i, 2) + t * speed) * h;
            double x = frac(rnd(i, 3) + t * (0.000012 + wind * 0.00002) + Math.sin(t * 0.0009 + i) * 0.006) * w;
            int a = 0x28 + (int) (rnd(i, 4) * 0x58);
            int size = rnd(i, 5) > 0.82 ? 2 : 1;
            int shade = 0x80 + (int) (rnd(i, 6) * 0x50);
            int c = (a << 24) | (shade << 16) | (shade << 8) | shade;
            g.fill((int) x, (int) y, (int) x + size, (int) y + size, c);
        }
    }

    /** Brasas laranja subindo da parte de baixo, tremeluzindo e sumindo. */
    private static void embers(GuiGraphics g, int w, int h, long t) {
        int n = Math.max(14, Math.min(40, w * h / 20000));
        for (int i = 0; i < n; i++) {
            double life = frac(rnd(i, 7) + t * (0.000035 + rnd(i, 8) * 0.00003));
            double x = rnd(i, 9) * w + Math.sin(t * 0.0012 + i * 3.1) * 14.0 * life;
            double y = h - life * h * 0.75;
            double flick = 0.6 + 0.4 * Math.sin(t * 0.012 + i * 5.3);
            int a = (int) ((1.0 - life) * 0xC0 * flick);
            if (a < 8) continue;
            int green = 0x60 + (int) (rnd(i, 10) * 0x50);
            int c = (a << 24) | (0xFF << 16) | (green << 8) | 0x20;
            int size = rnd(i, 11) > 0.7 ? 2 : 1;
            g.fill((int) x, (int) y, (int) x + size, (int) y + size, c);
        }
    }

    /** Granulado de filme: pontos aleatórios que mudam a cada ~80 ms. */
    private static void grain(GuiGraphics g, int w, int h, long t) {
        int frame = (int) (t / 80L);
        int n = Math.max(40, w * h / 9000);
        for (int i = 0; i < n; i++) {
            int x = (int) (rnd(i + frame * 31, 12) * w);
            int y = (int) (rnd(i + frame * 17, 13) * h);
            boolean light = rnd(i + frame, 14) > 0.5;
            g.fill(x, y, x + 1, y + 1, light ? 0x18FFFFFF : 0x30000000);
        }
    }

    /** Relâmpago distante: a cada ~16 s, dois clarões rápidos. */
    private static void lightning(GuiGraphics g, int w, int h, long t) {
        long period = 16_000L;
        long p = t % period;
        double a = 0;
        if (p < 90) a = 1.0 - p / 90.0;
        else if (p >= 160 && p < 380) a = 0.7 * (1.0 - (p - 160) / 220.0);
        if (a > 0.02) g.fill(0, 0, w, h, ((int) (a * 0x38) << 24) | 0xC8D4FF);
    }

    private Apocalypse() {}
}
