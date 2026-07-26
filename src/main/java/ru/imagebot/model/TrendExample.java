package ru.imagebot.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

@Data
@Entity
@Table(name = "trend_examples")
public class TrendExample {

    @Id
    private String trendName;

    private String fileId;
    private String description;
}
