package ru.imagebot.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

@Data
@Entity
@Table(name = "bot_users")
public class BotUser  {

    @Id
    private Long chatId;

    private String username;
    private String firstName;
    private int credits;
    private boolean active;
    private int generationsCount;
    private boolean welcomed;
}
