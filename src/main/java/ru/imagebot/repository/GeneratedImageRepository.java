package ru.imagebot.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.imagebot.model.GeneratedImage;
import java.util.List;

public interface GeneratedImageRepository extends JpaRepository<GeneratedImage, Long> {
    List<GeneratedImage> findByChatIdOrderByCreatedAtDesc(Long chatId);
}
