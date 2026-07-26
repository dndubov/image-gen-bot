package ru.imagebot.bot;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.objects.*;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.webapp.WebAppInfo;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import ru.imagebot.config.BotConfig;
import ru.imagebot.model.GeneratedImage;
import ru.imagebot.repository.GeneratedImageRepository;
import ru.imagebot.service.FalAiService;
import ru.imagebot.service.TrendPrompts;
import ru.imagebot.service.UserService;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class ImageBot extends TelegramLongPollingBot {

    private static final String MINI_APP_URL = "https://ai-lab-studio.pro";
    private static final String CHANNEL_URL = "https://t.me/AILabStudio";

    private final BotConfig botConfig;
    private final UserService userService;
    private final FalAiService falAiService;
    private final GeneratedImageRepository imageRepository;
    private final TrendPrompts trendPrompts;
    private final Map<Long, String> pendingTrendPrompts = new ConcurrentHashMap<>();

    public ImageBot(BotConfig botConfig, UserService userService,
                    FalAiService falAiService, GeneratedImageRepository imageRepository,
                    TrendPrompts trendPrompts) {
        super(botConfig.getBotToken());
        this.botConfig = botConfig;
        this.userService = userService;
        this.falAiService = falAiService;
        this.imageRepository = imageRepository;
        this.trendPrompts = trendPrompts;
    }

    @Override
    public String getBotUsername() {
        return botConfig.getBotUsername();
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasCallbackQuery()) {
            handleCallbackQuery(update.getCallbackQuery());
            return;
        }

        if (!update.hasMessage()) return;
        Message message = update.getMessage();

        Long chatId = message.getChatId();
        String username = message.getFrom().getUserName();
        String firstName = message.getFrom().getFirstName();
        boolean isAdmin = userService.isAdmin(chatId);

        userService.getOrCreateUser(chatId, username, firstName);

        if (!userService.isWelcomed(chatId)) {
            userService.markWelcomed(chatId);
            sendWelcome(chatId, firstName);
            return;
        }

        if (message.hasText()) {
            String text = message.getText();

            if (text.equals("/start")) {
                sendWelcome(chatId, firstName);
                return;
            }

            if (text.equals("/app")) {
                sendMessageWithAppButton(chatId, "🎨 Открой AI Lab Studio Mini App:");
                return;
            }

            if (text.equals("/admin")) {
                if (!isAdmin) { sendMessage(chatId, "⛔ Нет доступа."); return; }
                sendMessage(chatId, "📊 Статистика бота:\n\n" +
                    "👤 Пользователей: " + userService.getTotalUsers() + "\n" +
                    "🎨 Всего генераций: " + userService.getTotalGenerations());
                return;
            }

            if (text.equals("/buy")) { showBuyMenu(chatId); return; }
            if (text.equals("/ref")) { showReferralLink(chatId); return; }
            if (text.equals("/video")) { showVideoInstructions(chatId); return; }

            if (text.equals("/model")) {
                sendMessage(chatId, "🚧 Смена модели пока в разработке. Скоро добавим!");
                return;
            }

            if (text.equals("/hq")) {
                sendMessage(chatId, "🚧 Режим высокого качества пока в разработке. Скоро добавим!");
                return;
            }

            sendMessage(chatId, "🎨 Генерирую изображение, подожди...");
            try {
                String imageUrl = falAiService.generateTextUrl(text);
                byte[] imageBytes = falAiService.downloadBytes(imageUrl);
                saveToHistory(chatId, imageUrl, text);
                userService.spendCredit(chatId);
                sendPhoto(chatId, imageBytes, "✅ Готово!");
            } catch (Exception e) {
                log.error("Ошибка генерации", e);
                sendMessage(chatId, "⚠️ Что-то пошло не так. Попробуй ещё раз.");
            }
            return;
        }

        if (message.hasPhoto()) {
            String caption = message.getCaption();

            if (caption != null && caption.trim().startsWith("/setexample")) {
                handleSetExample(chatId, isAdmin, caption, message.getPhoto());
                return;
            }

            String trendPrompt = pendingTrendPrompts.remove(chatId);
            String prompt = trendPrompt != null ? trendPrompt : caption;

            if (prompt == null || prompt.isBlank()) {
                if (message.getMediaGroupId() != null) return;
                sendMessage(chatId, "📝 Добавь подпись к фото — опиши что нужно изменить.");
                return;
            }

            sendMessage(chatId, "🖼 Обрабатываю фото, подожди...");
            try {
                List<PhotoSize> photos = message.getPhoto();
                PhotoSize largest = photos.get(photos.size() - 1);
                byte[] photoBytes = downloadTelegramPhoto(largest.getFileId());
                String imageUrl = falAiService.generateImageUrl(prompt, photoBytes);
                byte[] resultBytes = falAiService.downloadBytes(imageUrl);
                saveToHistory(chatId, imageUrl, prompt);
                userService.spendCredit(chatId);
                sendPhoto(chatId, resultBytes, "✅ Готово!");
            } catch (Exception e) {
                log.error("Ошибка обработки фото", e);
                sendMessage(chatId, "⚠️ Что-то пошло не так. Попробуй ещё раз.");
            }
        }
    }

    private void handleCallbackQuery(CallbackQuery callbackQuery) {
        Long chatId = callbackQuery.getMessage().getChatId();
        String data = callbackQuery.getData();
        String firstName = callbackQuery.getFrom().getFirstName();

        if (data.equals("buy_credits")) {
            showBuyMenu(chatId);
        } else if (data.equals("tr_open") || data.equals("tr_list")) {
            sendTrendsMenu(chatId);
        } else if (data.equals("tr_back")) {
            sendWelcome(chatId, firstName);
        } else if (data.startsWith("tr_pick:")) {
            sendTrendDetail(chatId, data.substring("tr_pick:".length()));
        } else if (data.startsWith("tr_go:")) {
            startTrendCreation(chatId, data.substring("tr_go:".length()));
        } else if (data.equals("language")) {
            sendMessage(chatId, "🌐 Скоро доступно");
        } else if (data.equals("invite_friend")) {
            showReferralLink(chatId);
        } else if (data.equals("chat")) {
            sendMessage(chatId, "💬 Присоединяйся к нашему сообществу: @AILabStudioChat");
        } else if (data.equals("support")) {
            sendMessage(chatId, "🛠 По всем вопросам техподдержки пиши: @AILabStudioSupport");
        } else if (data.equals("video_gen")) {
            showVideoInstructions(chatId);
        } else {
            log.warn("Неизвестный callback_data: {}", data);
        }

        AnswerCallbackQuery answer = new AnswerCallbackQuery();
        answer.setCallbackQueryId(callbackQuery.getId());
        try { execute(answer); } catch (TelegramApiException e) { log.error("Answer callback error", e); }
    }

    private void sendTrendsMenu(Long chatId) {
        SendMessage message = new SendMessage();
        message.setChatId(chatId);
        message.setText("🌟 Выбери тренд:");
        message.setReplyMarkup(buildTrendsKeyboard());
        try { execute(message); } catch (TelegramApiException e) { log.error("Send error", e); }
    }

    private InlineKeyboardMarkup buildTrendsKeyboard() {
        List<TrendPrompts.Trend> all = TrendPrompts.ALL;
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        int pairCount = all.size() - 1;
        for (int i = 0; i < pairCount; i += 2) {
            rows.add(List.of(trendButton(all.get(i)), trendButton(all.get(i + 1))));
        }
        rows.add(List.of(trendButton(all.get(all.size() - 1))));

        InlineKeyboardButton back = new InlineKeyboardButton("← Назад");
        back.setCallbackData("tr_back");
        rows.add(List.of(back));

        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        markup.setKeyboard(rows);
        return markup;
    }

    private InlineKeyboardButton trendButton(TrendPrompts.Trend trend) {
        InlineKeyboardButton button = new InlineKeyboardButton(trend.label());
        button.setCallbackData("tr_pick:" + trend.id());
        return button;
    }

    private void sendTrendDetail(Long chatId, String id) {
        TrendPrompts.Trend trend = TrendPrompts.byId(id);
        if (trend == null) {
            sendMessage(chatId, "⚠️ Тренд не найден.");
            return;
        }

        String trendName = stripEmoji(trend.label());
        String text = "🎨 Тренд: " + trendName + "\n\n📝 " + trend.prompt();

        InlineKeyboardButton create = new InlineKeyboardButton("📸 Создать фото");
        create.setCallbackData("tr_go:" + trend.id());
        InlineKeyboardButton back = new InlineKeyboardButton("← Назад");
        back.setCallbackData("tr_list");

        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        markup.setKeyboard(List.of(List.of(create), List.of(back)));

        String exampleFileId = trendPrompts.getExampleFileId(trendName);

        if (exampleFileId != null && !exampleFileId.isBlank()) {
            SendPhoto photoMessage = new SendPhoto();
            photoMessage.setChatId(chatId);
            photoMessage.setPhoto(new InputFile(exampleFileId));
            photoMessage.setCaption(text);
            photoMessage.setReplyMarkup(markup);
            try { execute(photoMessage); } catch (TelegramApiException e) { log.error("Send error", e); }
            return;
        }

        SendMessage message = new SendMessage();
        message.setChatId(chatId);
        message.setText(text);
        message.setReplyMarkup(markup);
        try { execute(message); } catch (TelegramApiException e) { log.error("Send error", e); }
    }

    private void handleSetExample(Long chatId, boolean isAdmin, String caption, List<PhotoSize> photos) {
        if (!isAdmin) {
            sendMessage(chatId, "⛔ Нет доступа.");
            return;
        }

        String trendName = caption.trim().replaceFirst("(?i)^/setexample\\s*", "").trim();
        if (trendName.isEmpty()) {
            sendMessage(chatId, "⚠️ Укажи название тренда: /setexample LEGO-тренд");
            return;
        }

        PhotoSize largest = photos.get(photos.size() - 1);
        trendPrompts.saveExample(trendName, largest.getFileId());
        sendMessage(chatId, "✅ Пример для тренда " + trendName + " сохранён");
    }

    private void startTrendCreation(Long chatId, String id) {
        TrendPrompts.Trend trend = TrendPrompts.byId(id);
        if (trend == null) {
            sendMessage(chatId, "⚠️ Тренд не найден.");
            return;
        }
        pendingTrendPrompts.put(chatId, trend.prompt());
        sendMessage(chatId, "📸 Загрузи фото — я применю тренд «" + stripEmoji(trend.label()) + "»");
    }

    private String stripEmoji(String label) {
        int idx = label.indexOf(' ');
        return idx >= 0 ? label.substring(idx + 1) : label;
    }

    private void showBuyMenu(Long chatId) {
        sendMessage(chatId, "💳 Покупка кредитов\n\n🚧 Раздел в разработке. Скоро здесь появятся пакеты кредитов для покупки!");
    }

    private void showReferralLink(Long chatId) {
        String link = "https://t.me/" + botConfig.getBotUsername() + "?start=ref_" + chatId;
        sendMessage(chatId, "🎁 Приглашай друзей и получай бонусы!\n\nТвоя реферальная ссылка:\n" + link);
    }

    private void showVideoInstructions(Long chatId) {
        sendMessage(chatId, "🎬 Генерация видео\n\n🚧 Функция в разработке. Скоро можно будет создавать видео по описанию так же, как и изображения!");
    }

    private void saveToHistory(Long chatId, String imageUrl, String prompt) {
        try {
            GeneratedImage img = new GeneratedImage();
            img.setChatId(chatId);
            img.setImageUrl(imageUrl);
            img.setPrompt(prompt);
            imageRepository.save(img);
        } catch (Exception e) {
            log.warn("Failed to save image to history", e);
        }
    }

    private byte[] downloadTelegramPhoto(String fileId) throws TelegramApiException, java.io.IOException {
        GetFile getFileRequest = new GetFile();
        getFileRequest.setFileId(fileId);
        File telegramFile = execute(getFileRequest);
        String fileUrl = "https://api.telegram.org/file/bot" + botConfig.getBotToken() + "/" + telegramFile.getFilePath();
        return falAiService.downloadBytes(fileUrl);
    }

    private void sendWelcome(Long chatId, String firstName) {
        int credits = userService.getCredits(chatId);
        String name = (firstName != null && !firstName.isBlank()) ? firstName : "друг";
        String text =
            "Привет, " + name + "! 👋\n\n" +
            "🤖 Добро пожаловать в AI Lab Studio\n\n" +
            "📸 Загрузи до 2 фото и напиши что хочешь получить\n" +
            "🎨 Или просто опиши что нарисовать\n\n" +
            "💳 На балансе: " + credits + " кредитов\n\n" +
            "🔧 Смена модели: /model\n" +
            "⚡ Высокое качество: /hq";

        SendMessage message = new SendMessage();
        message.setChatId(chatId);
        message.setText(text);
        message.setReplyMarkup(buildStartKeyboard());

        try { execute(message); } catch (TelegramApiException e) { log.error("Send error", e); }
    }

    private InlineKeyboardMarkup buildStartKeyboard() {
        InlineKeyboardButton buyCredits = new InlineKeyboardButton("💳 Купить кредиты");
        buyCredits.setCallbackData("buy_credits");
        InlineKeyboardButton instTrends = new InlineKeyboardButton("🌟 Inst тренды");
        instTrends.setCallbackData("tr_open");

        InlineKeyboardButton language = new InlineKeyboardButton("🌐 Язык");
        language.setCallbackData("language");
        InlineKeyboardButton inviteFriend = new InlineKeyboardButton("🎁 Пригласить друга");
        inviteFriend.setCallbackData("invite_friend");

        InlineKeyboardButton chat = new InlineKeyboardButton("💬 Общение");
        chat.setCallbackData("chat");
        InlineKeyboardButton support = new InlineKeyboardButton("🛠 Тех поддержка");
        support.setCallbackData("support");

        InlineKeyboardButton webVersion = new InlineKeyboardButton("🌐 Веб версия");
        webVersion.setUrl(MINI_APP_URL);
        InlineKeyboardButton videoGen = new InlineKeyboardButton("🎬 Генерация видео");
        videoGen.setCallbackData("video_gen");

        InlineKeyboardButton channel = new InlineKeyboardButton("📢 Наш канал");
        channel.setUrl(CHANNEL_URL);

        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        markup.setKeyboard(List.of(
            List.of(buyCredits, instTrends),
            List.of(language, inviteFriend),
            List.of(chat, support),
            List.of(webVersion, videoGen),
            List.of(channel)
        ));
        return markup;
    }

    private void sendMessageWithAppButton(Long chatId, String text) {
        SendMessage message = new SendMessage();
        message.setChatId(chatId);
        message.setText(text);

        InlineKeyboardButton button = new InlineKeyboardButton("🎨 Открыть приложение");
        button.setWebApp(new WebAppInfo(MINI_APP_URL));
        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        markup.setKeyboard(List.of(List.of(button)));
        message.setReplyMarkup(markup);

        try { execute(message); } catch (TelegramApiException e) { log.error("Send error", e); }
    }

    private void sendPhoto(Long chatId, byte[] imageBytes, String caption) throws TelegramApiException {
        SendPhoto sendPhoto = new SendPhoto();
        sendPhoto.setChatId(chatId);
        sendPhoto.setPhoto(new InputFile(new ByteArrayInputStream(imageBytes), "image.png"));
        sendPhoto.setCaption(caption);
        execute(sendPhoto);
    }

    private void sendMessage(Long chatId, String text) {
        SendMessage message = new SendMessage();
        message.setChatId(chatId);
        message.setText(text);
        try { execute(message); } catch (TelegramApiException e) { log.error("Send error", e); }
    }
}
