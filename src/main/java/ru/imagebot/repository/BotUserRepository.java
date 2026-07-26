package ru.imagebot.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.imagebot.model.BotUser;

public interface BotUserRepository extends JpaRepository<BotUser, Long> {

    @Query("SELECT COALESCE(SUM(u.generationsCount), 0) FROM BotUser u")
    long sumGenerations();
}
