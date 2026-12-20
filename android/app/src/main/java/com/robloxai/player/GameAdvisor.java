package com.robloxai.player;

import android.graphics.Bitmap;

public final class GameAdvisor {
    private GameAdvisor() {}

    public static Result analyze(Bitmap current, Bitmap previous) {
        if (current == null || current.isRecycled()) {
            return new Result("Görüntü bekleniyor.", "Ekran yakalama iznini başlat.");
        }

        int width = current.getWidth();
        int height = current.getHeight();
        int stepX = Math.max(1, width / 48);
        int stepY = Math.max(1, height / 48);
        long luminanceTotal = 0;
        long saturationTotal = 0;
        long changed = 0;
        long samples = 0;

        boolean compare = previous != null && !previous.isRecycled()
            && previous.getWidth() == width && previous.getHeight() == height;

        for (int y = 0; y < height; y += stepY) {
            for (int x = 0; x < width; x += stepX) {
                int color = current.getPixel(x, y);
                int r = (color >> 16) & 255;
                int g = (color >> 8) & 255;
                int b = color & 255;
                luminanceTotal += (r * 299 + g * 587 + b * 114) / 1000;
                int max = Math.max(r, Math.max(g, b));
                int min = Math.min(r, Math.min(g, b));
                saturationTotal += max == 0 ? 0 : ((max - min) * 255 / max);

                if (compare) {
                    int old = previous.getPixel(x, y);
                    int delta = Math.abs(r - ((old >> 16) & 255))
                        + Math.abs(g - ((old >> 8) & 255))
                        + Math.abs(b - (old & 255));
                    if (delta > 75) changed++;
                }
                samples++;
            }
        }

        if (samples == 0) return new Result("Görüntü analiz edilemedi.", "Ekranı yeniden yakala.");

        int brightness = (int) (luminanceTotal / samples);
        int saturation = (int) (saturationTotal / samples);
        int motion = compare ? (int) (changed * 100 / samples) : -1;

        String scene = brightness < 45 ? "Karanlık sahne" :
            brightness > 205 ? "Aydınlık sahne" :
            saturation > 105 ? "Renkli sahne" : "Normal oyun görüntüsü";

        String advice;
        if (!compare) {
            advice = "İlk görüntü alındı. Birkaç saniye bekleyip değişimi ölç.";
        } else if (motion > 35) {
            advice = "Ekranda yoğun değişim var. Kamerayı ve çevredeki durumu kontrol et; acele karar verme.";
        } else if (motion > 10) {
            advice = "Orta düzey hareket algılandı. Hedefini ve güvenli rotanı kontrol et.";
        } else {
            advice = "Ekran büyük ölçüde sabit. Görev/hedef göstergelerini kontrol edip sonraki adımı seç.";
        }

        String details = scene + " • Parlaklık " + brightness
            + "/255 • Hareket değişimi " + (motion < 0 ? "ölçülüyor" : motion + "%");

        return new Result(details, advice);
    }

    public static final class Result {
        public final String details;
        public final String advice;
        Result(String details, String advice) {
            this.details = details;
            this.advice = advice;
        }
    }
}
