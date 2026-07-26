package ru.imagebot.service;

import org.springframework.stereotype.Service;
import ru.imagebot.model.TrendExample;
import ru.imagebot.repository.TrendExampleRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class TrendPrompts {

    public record Trend(String id, String label, String prompt) {}

    public static final List<Trend> ALL = List.of(
        new Trend("messi", "⚽ С Месси", "photorealistic portrait with Lionel Messi, stadium background, cinematic lighting, ultra detailed"),
        new Trend("daisies", "🌸 С ромашками", "portrait surrounded by white daisies, soft natural light, bokeh background, aesthetic"),
        new Trend("sea", "🌊 У моря", "portrait at the sea, golden hour, waves, cinematic, photorealistic"),
        new Trend("altitude", "🏔 Фото на высоте", "aerial portrait at high altitude, mountain peaks background, dramatic clouds, cinematic, breathtaking view"),
        new Trend("baby_collage", "👶 Бэби-коллаж", "baby photo collage, soft pastel colors, cute poses, studio lighting"),
        new Trend("ocean", "🌊 Океан", "portrait underwater ocean, bubbles, blue tones, cinematic"),
        new Trend("pet_coffee", "☕ Питомец с кофе", "portrait with cute pet and coffee cup, cozy cafe background, warm tones"),
        new Trend("magnet", "🧲 Магнитик", "person as a fridge magnet souvenir, flat design, colorful, cute"),
        new Trend("lego", "🧱 LEGO-тренд", "person transformed into LEGO world, LEGO bricks environment, vibrant colors, ultra detailed"),
        new Trend("coconut", "🥥 С кокосом", "portrait with coconut on tropical beach, summer vibes, palm trees, vibrant colors, sunny"),
        new Trend("stadium", "🏟 На стадионе", "portrait at football stadium, crowd background, dynamic lighting, photorealistic"),
        new Trend("water_lily", "🌸 Кувшинка", "portrait with water lilies, pond reflection, dreamy, soft light"),
        new Trend("big_face", "😊 Большое лицо", "close-up portrait, large face, studio lighting, fashion magazine style"),
        new Trend("dogs", "🐕 С собаками", "portrait with cute dogs, park background, happy, photorealistic"),
        new Trend("horses", "🐴 С лошадьми", "portrait with horses, field background, golden hour, cinematic"),
        new Trend("fashion", "👗 Фэшн-портрет", "high fashion portrait, magazine style, dramatic lighting, luxury background"),
        new Trend("seagulls", "🌊 Чайки", "portrait at sea with seagulls, sky background, cinematic, dreamy"),
        new Trend("bali_breakfast", "🌅 Завтрак Бали", "Bali breakfast aesthetic, tropical, rice field view, golden hour, lifestyle"),
        new Trend("corgi", "🐕 С Корги", "portrait with Corgi dog, park, happy, photorealistic, cute"),
        new Trend("tulips", "🌷 Тюльпаны", "portrait in tulip field, Netherlands style, colorful, spring, soft light"),
        new Trend("helicopter", "🚁 На вертолёте", "portrait in helicopter, city aerial view, cinematic, adventure"),
        new Trend("self_love", "❤️ Люби себя", "self-love portrait, golden light, flowers, empowering, aesthetic"),
        new Trend("sweet_heart", "💝 Сладкое сердце", "portrait with pink hearts, candy aesthetic, sweet, pastel colors")
    );

    private static final Map<String, Trend> BY_ID = new LinkedHashMap<>();
    static {
        for (Trend t : ALL) {
            BY_ID.put(t.id(), t);
        }
    }

    public static Trend byId(String id) {
        return BY_ID.get(id);
    }

    private final TrendExampleRepository trendExampleRepository;

    public TrendPrompts(TrendExampleRepository trendExampleRepository) {
        this.trendExampleRepository = trendExampleRepository;
    }

    public String getExampleFileId(String trendName) {
        return trendExampleRepository.findById(trendName)
                .map(TrendExample::getFileId)
                .orElse(null);
    }

    public void saveExample(String trendName, String fileId) {
        TrendExample example = trendExampleRepository.findById(trendName).orElseGet(TrendExample::new);
        example.setTrendName(trendName);
        example.setFileId(fileId);
        trendExampleRepository.save(example);
    }
}
