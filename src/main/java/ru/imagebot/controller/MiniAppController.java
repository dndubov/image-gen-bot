package ru.imagebot.controller;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import ru.imagebot.model.BotUser;
import ru.imagebot.model.GeneratedImage;
import ru.imagebot.repository.BotUserRepository;
import ru.imagebot.repository.GeneratedImageRepository;
import ru.imagebot.service.FalAiService;

import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MiniAppController {

    private final FalAiService falAiService;
    private final BotUserRepository userRepository;
    private final GeneratedImageRepository imageRepository;

    @GetMapping("/profile")
    public Map<String, Object> getProfile(@RequestParam Long chatId) {
        BotUser user = userRepository.findById(chatId).orElse(null);
        if (user == null) return Map.of("firstName", "Гость", "username", "", "generationsCount", 0, "stars", 0);
        return Map.of(
            "firstName", user.getFirstName() != null ? user.getFirstName() : "Гость",
            "username", user.getUsername() != null ? user.getUsername() : "",
            "generationsCount", user.getGenerationsCount(),
            "stars", user.getCredits()
        );
    }

    @GetMapping("/history")
    public List<Map<String, Object>> getHistory(@RequestParam Long chatId) {
        return imageRepository.findByChatIdOrderByCreatedAtDesc(chatId).stream()
            .map(img -> Map.<String, Object>of(
                "imageUrl", img.getImageUrl(),
                "prompt", img.getPrompt() != null ? img.getPrompt() : "",
                "createdAt", img.getCreatedAt().toString()
            ))
            .collect(Collectors.toList());
    }

    @PostMapping("/generate")
    public Map<String, Object> generate(@RequestBody GenerateRequest req) {
        try {
            log.info("MiniApp generate: chatId={} type={} prompt={}", req.getChatId(), req.getType(), req.getPrompt());
            String imageUrl;

            if ("image".equals(req.getType()) && req.getImageBase64() != null && !req.getImageBase64().isEmpty()) {
                String base64 = req.getImageBase64().replaceFirst("^data:image/[^;]+;base64,", "");
                byte[] imgBytes = Base64.getDecoder().decode(base64);
                imageUrl = falAiService.generateImageUrl(req.getPrompt(), imgBytes);
            } else {
                imageUrl = falAiService.generateTextUrl(req.getPrompt());
            }

            GeneratedImage record = new GeneratedImage();
            record.setChatId(req.getChatId());
            record.setImageUrl(imageUrl);
            record.setPrompt(req.getPrompt());
            imageRepository.save(record);

            userRepository.findById(req.getChatId()).ifPresent(u -> {
                u.setGenerationsCount(u.getGenerationsCount() + 1);
                userRepository.save(u);
            });

            return Map.of("success", true, "imageUrl", imageUrl);
        } catch (Exception e) {
            log.error("MiniApp generate error", e);
            return Map.of("success", false, "error", e.getMessage() != null ? e.getMessage() : "Ошибка генерации");
        }
    }

    @Data
    public static class GenerateRequest {
        private Long chatId;
        private String prompt;
        private String type;
        private String imageBase64;
    }
}
