package ru.imagebot.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.imagebot.config.BotConfig;
import ru.imagebot.model.BotUser;
import ru.imagebot.repository.BotUserRepository;

@Service
@RequiredArgsConstructor
public class UserService {

    private final BotUserRepository userRepository;
    private final BotConfig botConfig;

    public BotUser getOrCreateUser(Long chatId, String username, String firstName) {
        return userRepository.findById(chatId).orElseGet(() -> {
            BotUser user = new BotUser();
            user.setChatId(chatId);
            user.setUsername(username);
            user.setFirstName(firstName);
            user.setCredits(3);
            user.setActive(true);
            return userRepository.save(user);
        });
    }

    public boolean isAdmin(Long chatId) {
        return botConfig.getAdminIds().contains(chatId);
    }

    public boolean hasCredits(Long chatId) {
        if (isAdmin(chatId)) return true;
        return userRepository.findById(chatId)
                .map(u -> u.getCredits() > 0)
                .orElse(false);
    }

    public void spendCredit(Long chatId) {
        userRepository.findById(chatId).ifPresent(u -> {
            u.setGenerationsCount(u.getGenerationsCount() + 1);
            userRepository.save(u);
        });
    }

    public int getCredits(Long chatId) {
        return userRepository.findById(chatId)
                .map(BotUser::getCredits)
                .orElse(0);
    }

    public long getTotalUsers() {
        return userRepository.count();
    }

    public long getTotalGenerations() {
        return userRepository.sumGenerations();
    }

    public boolean isWelcomed(Long chatId) {
        return userRepository.findById(chatId).map(BotUser::isWelcomed).orElse(false);
    }

    public void markWelcomed(Long chatId) {
        userRepository.findById(chatId).ifPresent(u -> {
            u.setWelcomed(true);
            userRepository.save(u);
        });
    }
}
