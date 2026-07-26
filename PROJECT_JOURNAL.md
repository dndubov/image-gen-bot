# ai-lab-studio.pro — Image Generation Bot

## Текущее состояние

**Дата последней сессии:** 2026-07-15
**Бот:** (старое название NeuralBrush, актуальное — ai-lab-studio.pro)
**Сервер (старый):** aeza (`213.176.74.212`) — **УДАЛЁН** (просрочена оплата)
**Статус проекта:** код локально сохранён, сервер не работает, нужен новый деплой на Hetzner CX23

---

## О проекте

Telegram-бот для генерации изображений через fal.ai + Telegram Mini App (React).

**Бот:** (ранее @NeuralBrush_bot, переименован)
**Mini App URL:** https://ai-lab-studio.pro

**Telegram бот:** (старый @NeuralBrush_bot, сейчас переименован)

**Стек:**
- Java 17 + Spring Boot 3.1.5 + Spring Data JPA
- TelegramBots 6.5.0 (long-polling)
- fal.ai API (flux/schnell + nano-banana-pro/edit)
- OkHttp 4.12.0 + Jackson
- PostgreSQL (БД `imagebot`)
- Frontend: React 18 + Vite + Tailwind CSS (Telegram Web App)

---

## Архитектура

(Раньше назывался NeuralBrush, переименован в ai-lab-studio.pro)

```
image-gen-bot/
├── pom.xml                              — Maven (Spring Boot 3.1.5, Java 17)
├── src/main/java/ru/imagebot/
│   ├── ImageGenBotApplication.java      — @SpringBootApplication
│   ├── bot/
│   │   └── ImageBot.java                — Telegram long-polling бот
│   ├── config/
│   │   ├── BotConfig.java               — токен/username/admin ids
│   │   └── BotInitializer.java          — регистрация бота при старте
│   ├── controller/
│   │   └── MiniAppController.java       — REST /api/* для Mini App
│   ├── model/
│   │   ├── BotUser.java                 — users (PK chatId)
│   │   └── GeneratedImage.java          — generated_images (Id auto)
│   ├── repository/
│   │   ├── BotUserRepository.java
│   │   └── GeneratedImageRepository.java
│   └── service/
│       ├── FalAiService.java            — интеграция fal.ai (queue API)
│       └── UserService.java             — пользователи, кредиты, роли
├── src/main/resources/
│   └── application.properties           — конфиг (секреты!)
└── miniapp/                             — React Telegram Web App
    ├── package.json                     — React 18 + Vite + Tailwind
    ├── vite.config.js
    └── src/
        ├── App.jsx
        ├── api.js                       — REST клиент к /api/*
        ├── screens/
        │   ├── CreateScreen.jsx         — генерация txt2img/img2img
        │   ├── HistoryScreen.jsx        — история генераций
        │   ├── HomeScreen.jsx
        │   └── ProfileScreen.jsx        — профиль + статистика
        └── components/
            └── BottomNav.jsx
```

---

## Инфраструктура (бывшая)

- **Хостинг:** aeza.net — сервер `213.176.74.212` — **УДАЛЁН**
- **Путь на сервере:** `/opt/imagebot/project/` (исходники), `/opt/imagebot/image-gen-bot.jar` (JAR), `/opt/imagebot/config/application.properties` (конфиг)
- **Деплой:** Python paramiko → SFTP файлов → mvn build → systemctl restart imagebot
- **systemd сервис:** `imagebot` (JAR запускался как сервис)
- **База:** PostgreSQL на том же сервере, БД `imagebot`, пользователь `imagebot_user`

---

## API fal.ai

- **text-to-image:** `fal-ai/flux/schnell` — поле `prompt`
- **image-to-image:** `fal-ai/nano-banana-pro/edit` — поля `prompt` + `image_urls` (массив, не singular!)
- **Механизм:** Queue API (submit → poll status → fetch result), таймаут 3 мин (60 попыток × 3 сек)
- **Ключ:** `740a6a70-7869-4b69-9ab7-0e5e8bf757c2:1a1794ff6bc3dedd78f6ef8411ccd7ad`

---

## API endpoints (REST, для Mini App)

Все под `/api/`:
- `GET /api/profile?chatId=...` — профиль пользователя
- `GET /api/history?chatId=...` — история генераций
- `POST /api/generate` — генерация (body: `{ chatId, prompt, type: "text"|"image", imageBase64? }`)

---

## Бизнес-логика

- Пользователь пишет текст → text-to-image через flux/schnell
- Пользователь загружает фото с подписью → image-to-image через nano-banana-pro
- При старте — приветствие с кнопкой Mini App (WebAppInfo)
- Команды: `/start` (приветствие), `/app` (Mini App), `/admin` (статистика)
- История генераций сохраняется в БД (`generated_images`)
- Кредитная система: админы безлимит, обычным юзерам списывается кредит

---

## Конфиденциальные данные (были на aeza, сейчас лежат в `application.properties` локально)

- **Токен бота:** `8872555103:AAEBFlg1qXQ8K3BI4MIfX8ehuRRjs5MLrSQ`
- **API ключ fal.ai:** `740a6a70-7869-4b69-9ab7-0e5e8bf757c2:1a1794ff6bc3dedd78f6ef8411ccd7ad`
- **Пароль PostgreSQL:** `jrO2#Vo7#`
- **Домен Mini App:** https://ai-lab-studio.pro

⚠️ Все секреты засветились в чате — желательно сменить при следующем деплое.
⚠️ В коде остались старые упоминания NeuralBrush — при деплое заменить на новое название.

---

## История изменений

### 2026-06-10 — Миграция с Hugging Face на fal.ai
- Создан `FalAiService.java` — интеграция fal.ai Queue API
- Обновлён `ImageBot.java` — txt2img + img2img, удалена система бесплатных кредитов
- Добавлен `GeneratedImage` + репозиторий — история генераций
- Добавлен `MiniAppController` — REST для Telegram Web App
- Добавлен `BotInitializer.java` — регистрация бота через ContextRefreshedEvent
- Добавлена зависимость OkHttp 4.12.0 в `pom.xml`
- Добавлен `fal.api.key` в конфиг
- Удалён `HuggingFaceService.java`
- Деплой: SFTP → mvn build → systemctl restart

### Ранее — Создание бота (Hugging Face)
- Бот на Hugging Face (FLUX.1-schnell через HF Inference API)
- Система бесплатных кредитов (3 кредита при регистрации)
- Telegram-бот с txt2img

---

## 📅 Сессия 2026-07-17

- Старый aeza-сервер (`213.176.74.212`) удалён за неуплату
- Создан `PROJECT_JOURNAL.md` для проекта
- Код сохранён локально, проект готов к передеплою
- Старое название бота — NeuralBrush (код содержит упоминания, при деплое заменить)
- Функция замены лица (face swap) — в коде не обнаружена, удалять нечего
- Выбран хостинг для нового деплоя: aeza.net (CLts-1, ~€4.94/мес) или Hetzner (CX23/CAX11, ~€3.49-3.99/мес)
- Решение не принято — пауза
- Просматривали @nanaaa_banana_bot (58K users/мес) для сравнения функционала
