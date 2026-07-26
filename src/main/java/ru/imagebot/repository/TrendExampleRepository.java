package ru.imagebot.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.imagebot.model.TrendExample;

public interface TrendExampleRepository extends JpaRepository<TrendExample, String> {
}
