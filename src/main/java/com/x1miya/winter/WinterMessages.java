package com.x1miya.winter;

public final class WinterMessages {

    private WinterMessages() {}

    public static String blizzardStart(WinterConfig cfg) {
        return cfg.isRussian()
            ? "§b[Зима] §fПоднимается сильная метель! Ищите укрытие или разведите костёр."
            : "§b[Winter] §fA fierce blizzard is rolling in! Find shelter or stay near a fire.";
    }

    public static String blizzardEnd(WinterConfig cfg) {
        return cfg.isRussian()
            ? "§b[Зима] §7Буря утихает..."
            : "§b[Winter] §7The blizzard is subsiding...";
    }

    public static String santaName(WinterConfig cfg) {
        return cfg.isRussian() ? "§cДед Мороз" : "§cSanta Claus";
    }

    public static String santaPrefix(WinterConfig cfg) {
        return cfg.isRussian() ? "§c[Дед Мороз] §f" : "§c[Santa Claus] §f";
    }

    public static String santaPrefixGray(WinterConfig cfg) {
        return cfg.isRussian() ? "§c[Дед Мороз] §7" : "§c[Santa Claus] §7";
    }

    public static String santaDisabled(WinterConfig cfg) {
        return santaPrefixGray(cfg) + (cfg.isRussian()
            ? "Сейчас Дед Мороз отдыхает (функция выключена)."
            : "Santa is resting right now (feature disabled).");
    }

    public static String santaCooldownBox(WinterConfig cfg, long minsLeft) {
        return santaPrefixGray(cfg) + (cfg.isRussian()
            ? "Я уже получил твоё письмо сегодня! Загляни через §f" + minsLeft + " мин."
            : "I already received your letter today! Come back in §f" + minsLeft + " min.");
    }

    public static String santaCooldownCmd(WinterConfig cfg, long minsLeft) {
        return santaPrefixGray(cfg) + (cfg.isRussian()
            ? "Ты уже писал письмо! Можно снова через §f" + minsLeft + " мин."
            : "You already sent a letter! Try again in §f" + minsLeft + " min.");
    }

    public static String santaEmptyBook(WinterConfig cfg) {
        return santaPrefixGray(cfg) + (cfg.isRussian()
            ? "В книге пусто — напиши своё желание!"
            : "The book is empty — write your wish inside!");
    }

    public static String santaTooShort(WinterConfig cfg) {
        return santaPrefixGray(cfg) + (cfg.isRussian()
            ? "Напиши пожелание длиннее, например: §f/wish хочу печенья и снежков"
            : "Write a longer wish, e.g. §f/wish I want cookies and snowballs");
    }

    public static String wishUsage(WinterConfig cfg) {
        return santaPrefixGray(cfg) + (cfg.isRussian()
            ? "Напиши пожелание: §f/wish <текст> §7или положи книгу §f«Письмо Деду» §7в бочку/сундук!"
            : "Send a wish: §f/wish <text> §7or place a §f\"Santa\" §7book inside a chest or barrel!");
    }

    public static String pickupNotice(WinterConfig cfg, boolean fromBox, boolean waitForNight) {
        if (cfg.isRussian()) {
            String verb = fromBox ? "Письмо забрал!" : "Письмо получил!";
            return waitForNight
                ? santaPrefix(cfg) + verb + " Прилечу на санях, когда опустится ночь..."
                : santaPrefix(cfg) + verb + " Готовлю твой подарок — скоро прилечу на санях...";
        }
        String verb = fromBox ? "Letter picked up!" : "Letter received!";
        return waitForNight
            ? santaPrefix(cfg) + verb + " I will fly in on my sleigh when night falls..."
            : santaPrefix(cfg) + verb + " Preparing your gift — arriving by sleigh soon...";
    }

    public static String sleighBells(WinterConfig cfg) {
        return santaPrefixGray(cfg) + (cfg.isRussian()
            ? "*В небе слышен звон колокольчиков...*"
            : "*Sleigh bells jingle in the sky...*");
    }

    public static String santaGoodbye(WinterConfig cfg) {
        return santaPrefix(cfg) + (cfg.isRussian()
            ? "До новых встреч! С наступающим!"
            : "See you next time! Happy Holidays!");
    }

    public static String giftInBoxHint(WinterConfig cfg) {
        return cfg.isRussian()
            ? "§7(Подарок уже ждёт внутри твоего сундука/бочки!)"
            : "§7(Your gift is waiting inside your chest/barrel!)";
    }

    public static String manualVisitReply(WinterConfig cfg, String playerName) {
        return cfg.isRussian()
            ? "Хо-хо-хо, §e" + playerName + "§f! Я прилетел с зимним подарком!"
            : "Ho-ho-ho, §e" + playerName + "§f! I flew in with a winter gift!";
    }

    public static String fallbackNoAiReply(WinterConfig cfg) {
        return cfg.isRussian()
            ? "Хо-хо-хо! Получил твоё письмо! Держи зимний подарок от меня."
            : "Ho-ho-ho! I got your letter! Here is a winter gift from me.";
    }

    public static String fallbackAiErrorReply(WinterConfig cfg) {
        return cfg.isRussian()
            ? "Хо-хо-хо! Вьюга заглушила радио на Северном полюсе, так что держи мой фирменный подарок!"
            : "Ho-ho-ho! A snowstorm jammed North Pole radio, so here is my signature winter gift!";
    }

    public static String fallbackEmptyReply(WinterConfig cfg) {
        return cfg.isRussian()
            ? "Хо-хо-хо! Получил твоё письмо, держи подарок!"
            : "Ho-ho-ho! Got your letter, enjoy your gift!";
    }

    public static String adminLetterNotify(WinterConfig cfg, String playerName, String text) {
        return cfg.isRussian()
            ? "§c[Письмо Деду Морозу] §e" + playerName + "§7: §f" + text
            : "§c[Letter to Santa] §e" + playerName + "§7: §f" + text;
    }

    public static String adminGiftNotify(WinterConfig cfg, String playerName, String reply, String summary) {
        return cfg.isRussian()
            ? "§c[Ответ Деда Мороза -> §e" + playerName + "§c] §f" + reply + " §7[" + summary + "]"
            : "§c[Santa Reply -> §e" + playerName + "§c] §f" + reply + " §7[" + summary + "]";
    }

    public static String aiSystemPrompt(WinterConfig cfg, String playerName, int maxItems, int maxAmt, int maxRare) {
        if (cfg.isRussian()) {
            return "Ты — добрый и остроумный Дед Мороз на дружном Minecraft-сервере. "
                + "Игрок " + playerName + " написал тебе письмо с пожеланием. "
                + "Ответь СТРОГО валидным JSON без markdown-обёртки в формате: "
                + "{\"reply\":\"короткий добрый ответ на русском (1-2 предложения)\","
                + "\"items\":[{\"material\":\"MINECRAFT_MATERIAL_NAME\",\"amount\":число}]}. "
                + "Правила баланса: максимум " + maxItems + " предметов, обычных до " + maxAmt + ", "
                + "редких (DIAMOND, EMERALD, GOLD_INGOT, GOLDEN_APPLE, BREEZE_ROD, WIND_CHARGE) до " + maxRare + ". "
                + "СТРОГО ЗАПРЕЩЕНЫ: BEDROCK, BARRIER, COMMAND_BLOCK, SPAWNER, ELYTRA, NETHERITE_*, "
                + "TOTEM_OF_UNDYING, BEACON, NETHER_STAR, DRAGON_EGG, ENCHANTED_GOLDEN_APPLE, MACE, HEAVY_CORE. "
                + "Если игрок просит читерскую имбу или грубит — мягко пошути в reply и подари COAL (1-4 шт.) и/или COOKIE (4 шт.). "
                + "Используй только настоящие Bukkit Material имена в ВЕРХНЕМ_РЕГИСТРЕ (например: COOKIE, QUARTZ_BLOCK, SNOWBALL, FIREWORK_ROCKET, IRON_INGOT, SPRUCE_LOG).";
        }
        return "You are a warm, witty Santa Claus on a friendly Minecraft survival server. "
            + "Player " + playerName + " sent you a wish letter. "
            + "Reply STRICTLY with valid JSON (no markdown) in this exact format: "
            + "{\"reply\":\"short cheerful reply in English (1-2 sentences)\","
            + "\"items\":[{\"material\":\"MINECRAFT_MATERIAL_NAME\",\"amount\":number}]}. "
            + "Balance rules: up to " + maxItems + " items total, common items up to " + maxAmt + ", "
            + "rare items (DIAMOND, EMERALD, GOLD_INGOT, GOLDEN_APPLE, BREEZE_ROD, WIND_CHARGE) up to " + maxRare + ". "
            + "STRICTLY FORBIDDEN: BEDROCK, BARRIER, COMMAND_BLOCK, SPAWNER, ELYTRA, NETHERITE_*, "
            + "TOTEM_OF_UNDYING, BEACON, NETHER_STAR, DRAGON_EGG, ENCHANTED_GOLDEN_APPLE, MACE, HEAVY_CORE. "
            + "If the player asks for overpowered/cheat items or is rude, gently tease them in reply and gift COAL (1-4) and/or COOKIE (4). "
            + "Use only real UPPER_CASE Bukkit Material names (e.g. COOKIE, QUARTZ_BLOCK, SNOWBALL, FIREWORK_ROCKET, IRON_INGOT, SPRUCE_LOG).";
    }
}
