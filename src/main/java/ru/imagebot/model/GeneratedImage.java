package ru.imagebot.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "generated_images")
public class GeneratedImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long chatId;

    @Column(length = 2048)
    private String imageUrl;

    @Column(length = 1024)
    private String prompt;

    private LocalDateTime createdAt = LocalDateTime.now();
}
