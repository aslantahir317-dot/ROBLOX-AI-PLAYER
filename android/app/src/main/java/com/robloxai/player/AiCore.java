package com.robloxai.player;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Locale;

/**
 * Central task router for the app.
 *
 * This is an extensible local coordinator, not a language model. It classifies
 * requests and selects a capability module. A real LLM provider can be added
 * behind this boundary without coupling it to the Android UI.
 */
public final class AiCore {
    public enum Agent {
        GAME, CODING, RESEARCH, GENERAL
    }

    public static final class Reply {
        public final Agent agent;
        public final String title;
        public final String message;

        Reply(Agent agent, String title, String message) {
            this.agent = agent;
            this.title = title;
            this.message = message;
        }
    }

    private static final String PREFS = "roblox_ai_player_memory";
    private static final String LAST_TASK = "last_task";
    private static final String TASK_COUNT = "task_count";

    private final SharedPreferences memory;

    public AiCore(Context context) {
        memory = context.getApplicationContext()
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public Reply handle(String rawTask) {
        String task = rawTask == null ? "" : rawTask.trim();
        if (task.isEmpty()) {
            return new Reply(Agent.GENERAL, "Görev gerekli",
                "Bir görev yaz: oyun analizi, kodlama, araştırma veya genel soru.");
        }

        String normalized = task.toLowerCase(Locale.ROOT);
        Agent agent = chooseAgent(normalized);
        memory.edit()
            .putString(LAST_TASK, task)
            .putInt(TASK_COUNT, memory.getInt(TASK_COUNT, 0) + 1)
            .apply();

        switch (agent) {
            case GAME:
                return new Reply(agent, "Oyun ajanı",
                    "Bu görev oyun analizine yönlendirildi. Ekran gözlemini başlat; " +
                    "mevcut sürüm görüntü değişimini ölçebilir ancak oyun nesnelerini " +
                    "ve görevleri henüz tanıyamaz veya karakteri kontrol edemez.");
            case CODING:
                return new Reply(agent, "Kodlama ajanı",
                    "Kodlama görevi seçildi. İsteği dosya, platform ve beklenen sonuçla " +
                    "netleştir. Bu sürüm henüz kendi başına kod üreten bir dil modeli " +
                    "içermiyor; proje araçları ve kod üretim modülü bu arayüze bağlanacak.");
            case RESEARCH:
                return new Reply(agent, "Araştırma ajanı",
                    "Araştırma görevi seçildi. Konuyu ve güvenilir kaynak ihtiyacını " +
                    "belirt. Bu yerel sürüm internete bağlanıp canlı arama yapmıyor.");
            default:
                return new Reply(agent, "Genel asistan",
                    "Görev alındı. Bu uygulamanın yerel çekirdeği görevleri sınıflandırıp " +
                    "ilgili modüle yönlendiriyor. Doğal dilde kapsamlı cevaplar için " +
                    "daha sonra güvenli bir AI model sağlayıcısı bağlanmalı.");
        }
    }

    private Agent chooseAgent(String text) {
        if (containsAny(text, "roblox", "oyun", "99 nights", "orman", "granny",
                "karakter", "harita", "görev yap", "envanter")) {
            return Agent.GAME;
        }
        if (containsAny(text, "kod", "program", "java", "python", "uygulama",
                "apk", "hata", "debug", "yazılım")) {
            return Agent.CODING;
        }
        if (containsAny(text, "araştır", "kaynak bul", "internette", "karşılaştır",
                "güncel bilgi", "haber")) {
            return Agent.RESEARCH;
        }
        return Agent.GENERAL;
    }

    private boolean containsAny(String text, String... terms) {
        for (String term : terms) {
            if (text.contains(term)) return true;
        }
        return false;
    }

    public String getLastTask() {
        return memory.getString(LAST_TASK, "");
    }

    public int getTaskCount() {
        return memory.getInt(TASK_COUNT, 0);
    }
}
