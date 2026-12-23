package com.x1miya.winter;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.block.DoubleChest;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;

public final class SantaManager {

    public static final String SANTA_TAG = "x1_winter_santa";

    private static final String SANTA_TEX_VALUE =
        "ewogICJ0aW1lc3RhbXAiIDogMTc5ODA0NTk2ODc2NCwKICAicHJvZmlsZUlkIiA6ICJjN2ZkZGI5YWFkZmQ0YmUzYjMyNmQ3MDBkZjI1MmU4OCIsCiAgInByb2ZpbGVOYW1lIiA6ICJTYW50YSIsCiAgInNpZ25hdHVyZVJlcXVpcmVkIiA6IHRydWUsCiAgInRleHR1cmVzIiA6IHsKICAgICJTS0lOIiA6IHsKICAgICAgInVybCIgOiAiaHR0cDovL3RleHR1cmVzLm1pbmVjcmFmdC5uZXQvdGV4dHVyZS8zZjg2NjgyMWJmYmY1MWMwNWZmNzk4YWYxMDk1NzVhZmZhMThjNzc5MTUxODEwYjUyZTk5YzU0N2MzMzc5ZWI3IgogICAgfQogIH0KfQ==";
    private static final String SANTA_TEX_SIG =
        "BGU/O64WH1t9+9sJmVC8Vp5aPRNenMzfT1/NDEFE8gPuHsJzWrzud9/26+2rLgWtFoQCLuVVTEoymk/k/fIArPV7isjK+dqxc+fdOFHK3H2xZUN/OvHHMbtoQDmaJFfslCFnU/4/wS/ZeDyMgx/TDnY2qlHsSdJSf/cJAJK675DzJeYmQYx5go65+0H8S4Sv7SiUJwwDqu7e2VfkhzsATc/AqEmZNSYrxLKpM9YxijumTwGmAog7Q7c9jgX9g1TJadNPG4n8zSqi8pGgorWegNfZg9SAM3kNCRzUZXIMrfo5YbHX2u/owT0NHvZGUzL5QTPXkN+LI9TVJr1F336XY+Ei7d0EPFIY+RXnlcBshMAOvJGKoAK02Tx9smE2gdiMxQ5ZjFLH9tTBz0g/VKqKx823Dr6aBy4SYVhITXQcqSD9EAEECPy1diL4B0fwwln0oGx2gjcQpx5AoxcDIJInwsj1cQ75uEB57Cv/74YCBGWl0wODU46f+eMwUrel2fOT2WcbERKLWuCd9M1hide77vBnyU7ejuGRSgUa64NZXNf0ERfcQH7/Yp7j1PqLmhJFuyWkHM3uv4NrTkYKnhnhCo51Mys2g02c01PUKD2NFJ1ml3EbQJJMmV+mKAx155pNRw9NlgyMJjrGFouIzFkhrgdb1lCECGYm2ZaI8hnTwsU=";

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final Set<String> RARE_MATERIALS = Set.of(
        "DIAMOND", "DIAMOND_BLOCK", "EMERALD", "EMERALD_BLOCK",
        "GOLD_INGOT", "GOLD_BLOCK", "GOLDEN_APPLE", "ANCIENT_DEBRIS",
        "HEART_OF_THE_SEA", "TRIDENT", "SHULKER_SHELL", "NETHER_QUARTZ_ORE",
        "BREEZE_ROD", "WIND_CHARGE"
    );
    private static final Set<String> HARD_BLOCKED = Set.of(
        "BEDROCK", "BARRIER", "LIGHT", "SPAWNER", "END_PORTAL_FRAME",
        "COMMAND_BLOCK", "CHAIN_COMMAND_BLOCK", "REPEATING_COMMAND_BLOCK",
        "COMMAND_BLOCK_MINECART", "STRUCTURE_BLOCK", "STRUCTURE_VOID",
        "JIGSAW", "DEBUG_STICK", "KNOWLEDGE_BOOK", "ELYTRA",
        "TOTEM_OF_UNDYING", "BEACON", "NETHER_STAR", "DRAGON_EGG",
        "ENCHANTED_GOLDEN_APPLE", "REINFORCED_DEEPSLATE", "TRIAL_SPAWNER", "VAULT",
        "MACE", "HEAVY_CORE", "OMINOUS_TRIAL_KEY"
    );

    private static final Pattern ITEMS_OBJ_PATTERN = Pattern.compile(
        "\\{[^{}]*\"material\"\\s*:\\s*\"([A-Za-z0-9_:]+)\"[^{}]*\"amount\"\\s*:\\s*(\\d+)[^{}]*\\}"
    );
    private static final Pattern ITEMS_OBJ_REV_PATTERN = Pattern.compile(
        "\\{[^{}]*\"amount\"\\s*:\\s*(\\d+)[^{}]*\"material\"\\s*:\\s*\"([A-Za-z0-9_:]+)\"[^{}]*\\}"
    );

    private final WinterPlugin plugin;
    private final WinterConfig config;
    private final File wishesFile;
    private final File cooldownsFile;
    private final HttpClient httpClient;
    private final Map<UUID, Long> lastWishMs = new HashMap<>();
    private final List<SantaSleighSequence> activeSequences = new ArrayList<>();
    private final List<PendingDelivery> pendingDeliveries = new ArrayList<>();

    public SantaManager(WinterPlugin plugin, WinterConfig config) {
        this.plugin = plugin;
        this.config = config;
        this.wishesFile = new File(plugin.getDataFolder(), "wishes.log");
        this.cooldownsFile = new File(plugin.getDataFolder(), "cooldowns.txt");
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();
        loadCooldowns();
    }

    public void cleanupAllActive() {
        saveCooldowns();
        pendingDeliveries.clear();
        List<SantaSleighSequence> copy = new ArrayList<>(activeSequences);
        activeSequences.clear();
        for (SantaSleighSequence seq : copy) {
            seq.cleanup();
        }
    }

    private void loadCooldowns() {
        if (!cooldownsFile.exists()) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(cooldownsFile.toPath(), StandardCharsets.UTF_8);
            for (String line : lines) {
                int eq = line.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                try {
                    UUID uid = UUID.fromString(line.substring(0, eq).trim());
                    long ts = Long.parseLong(line.substring(eq + 1).trim());
                    lastWishMs.put(uid, ts);
                } catch (IllegalArgumentException ignored) {
                }
            }
        } catch (IOException ignored) {
        }
    }

    private void recordCooldown(Player player) {
        if (player == null) {
            return;
        }
        lastWishMs.put(player.getUniqueId(), System.currentTimeMillis());
        saveCooldowns();
    }

    private void saveCooldowns() {
        try {
            File parent = cooldownsFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            long cutoff = System.currentTimeMillis() - (Math.max(1, config.getWishCooldownHours()) * 3600_000L);
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<UUID, Long> e : lastWishMs.entrySet()) {
                if (e.getValue() != null && e.getValue() >= cutoff) {
                    sb.append(e.getKey()).append('=').append(e.getValue()).append(System.lineSeparator());
                }
            }
            File tmp = new File(parent, "cooldowns.txt.tmp");
            Files.writeString(tmp.toPath(), sb.toString(), StandardCharsets.UTF_8);
            Files.move(tmp.toPath(), cooldownsFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {
        }
    }

    public boolean isOnCooldown(Player player) {
        if (config.isSantaBypassAdminCooldown()
            && (player.isOp() || player.hasPermission("winterevent.admin"))) {
            return false;
        }
        int hours = config.getWishCooldownHours();
        if (hours <= 0) {
            return false;
        }
        Long last = lastWishMs.get(player.getUniqueId());
        if (last == null) {
            return false;
        }
        return (System.currentTimeMillis() - last) < (hours * 3600_000L);
    }

    public long getCooldownMinutesLeft(Player player) {
        Long last = lastWishMs.get(player.getUniqueId());
        if (last == null) {
            return 0L;
        }
        long remainMs = (config.getWishCooldownHours() * 3600_000L) - (System.currentTimeMillis() - last);
        return Math.max(1L, remainMs / 60_000L);
    }

    public boolean isSantaBook(ItemStack item, String containerTitle) {
        if (item == null) {
            return false;
        }
        Material mat = item.getType();
        if (mat != Material.WRITTEN_BOOK && mat != Material.WRITABLE_BOOK) {
            return false;
        }
        List<String> titles = config.getLetterTitles();
        if (titles == null || titles.isEmpty()) {
            return false;
        }
        if (matchesAny(containerTitle, titles)) {
            return true;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof BookMeta bm) {
            if (matchesAny(bm.getTitle(), titles)) {
                return true;
            }
            if (matchesAny(bm.getDisplayName(), titles)) {
                return true;
            }
            List<String> pages = bm.getPages();
            if (pages != null && !pages.isEmpty()) {
                String p1 = pages.get(0);
                String firstLine = p1 == null ? "" : p1.split("\\R", 2)[0];
                if (matchesAny(firstLine, titles)) {
                    return true;
                }
            }
        }
        return false;
    }

    public String extractBookText(ItemStack item) {
        if (item == null) {
            return "";
        }
        ItemMeta meta = item.getItemMeta();
        if (!(meta instanceof BookMeta bm)) {
            return "";
        }
        List<String> pages = bm.getPages();
        if (pages == null || pages.isEmpty()) {
            return bm.getTitle() == null ? "" : bm.getTitle().trim();
        }
        StringBuilder sb = new StringBuilder();
        for (String page : pages) {
            if (page != null && !page.isBlank()) {
                if (sb.length() > 0) {
                    sb.append(' ');
                }
                sb.append(page.replace('\n', ' ').replace('\r', ' ').trim());
            }
        }
        String text = sb.toString().trim();
        if (text.length() > 500) {
            text = text.substring(0, 500);
        }
        return text;
    }

    public boolean processContainerLetter(Player player, Inventory inv, String containerTitle) {
        if (!config.isSantaEnabled() || inv == null) {
            return false;
        }
        InventoryHolder holder = inv.getHolder();
        Location effectLoc = null;
        if (holder instanceof Container c) {
            effectLoc = c.getLocation().add(0.5, 1.0, 0.5);
        } else if (holder instanceof DoubleChest dc) {
            Location dloc = dc.getLocation();
            if (dloc == null) {
                return false;
            }
            effectLoc = dloc.add(0.5, 1.0, 0.5);
        } else if (holder instanceof BlockState bs) {
            effectLoc = bs.getLocation().add(0.5, 1.0, 0.5);
        } else {
            return false;
        }

        for (int slot = 0; slot < inv.getSize(); slot++) {
            ItemStack stack = inv.getItem(slot);
            if (!isSantaBook(stack, containerTitle)) {
                continue;
            }
            if (isOnCooldown(player)) {
                player.sendMessage("§c[Дед Мороз] §7Я уже получил твоё письмо сегодня! Загляни через §f"
                    + getCooldownMinutesLeft(player) + " мин.");
                return false;
            }
            String wishText = extractBookText(stack);
            if (wishText.isBlank()) {
                player.sendMessage("§c[Дед Мороз] §7В книге пусто — напиши своё желание!");
                return false;
            }

            // Take the letter out of the container
            if (stack.getAmount() > 1) {
                stack.setAmount(stack.getAmount() - 1);
                inv.setItem(slot, stack);
            } else {
                inv.setItem(slot, null);
            }

            final Location boxLoc = effectLoc;
            final Inventory targetInv = inv;
            recordCooldown(player);
            appendWishLog(player.getName(), "container", wishText);
            notifyAdmins("§c[Письмо Деду Морозу] §e" + player.getName() + "§7: §f" + wishText);

            // Delay 1.5s so player hears & sees Santa pick up the letter after closing the barrel/chest
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                playMagicEffect(boxLoc);
                player.sendMessage(buildPickupNotice(player.getWorld(), true));
                fulfillWish(player, wishText, targetInv, boxLoc);
            }, 30L);
            return true;
        }
        return false;
    }

    public void processDirectWish(Player player, String wishText, String source) {
        if (!config.isSantaEnabled()) {
            player.sendMessage("§c[Дед Мороз] §7Сейчас Дед Мороз отдыхает (функция выключена).");
            return;
        }
        if (isOnCooldown(player)) {
            player.sendMessage("§c[Дед Мороз] §7Ты уже писал письмо! Можно снова через §f"
                + getCooldownMinutesLeft(player) + " мин.");
            return;
        }
        String clean = wishText == null ? "" : wishText.trim();
        if (clean.length() < 3) {
            player.sendMessage("§c[Дед Мороз] §7Напиши пожелание длиннее, например: §f/wish хочу печенья и снежков");
            return;
        }
        if (clean.length() > 500) {
            clean = clean.substring(0, 500);
        }
        recordCooldown(player);
        appendWishLog(player.getName(), source, clean);
        notifyAdmins("§c[Письмо Деду Морозу] §e" + player.getName() + "§7: §f" + clean);
        player.sendMessage(buildPickupNotice(player.getWorld(), false));
        playMagicEffect(player.getLocation().add(0, 1.2, 0));
        fulfillWish(player, clean, null, null);
    }

    private String buildPickupNotice(World w, boolean fromBox) {
        String verb = fromBox ? "Письмо забрал!" : "Письмо получил!";
        if (config.isSantaNightOnly() && !isSantaNight(w)) {
            return "§c[Дед Мороз] §f" + verb + " Прилечу на санях, когда опустится ночь...";
        }
        return "§c[Дед Мороз] §f" + verb + " Готовлю твой подарок — скоро прилечу на санях...";
    }

    private static boolean isSantaNight(World w) {
        if (w == null) {
            return true;
        }
        long t = w.getTime();
        return t >= 12800L && t <= 23200L;
    }

    private void fulfillWish(Player player, String wishText, Inventory containerInv, Location boxLoc) {
        int minSec = config.getSantaMinDeliveryDelaySeconds();
        int maxSec = Math.max(minSec, config.getSantaMaxDeliveryDelaySeconds());
        long delaySec = (minSec == maxSec)
            ? minSec
            : ThreadLocalRandom.current().nextInt(minSec, maxSec + 1);
        final long readyAtMs = System.currentTimeMillis() + (delaySec * 1000L);
        String apiKey = config.getGeminiApiKey();

        if (!config.isSantaAiEnabled() || apiKey == null || apiKey.isBlank()) {
            enqueueDelivery(
                player, containerInv, boxLoc, readyAtMs,
                "Хо-хо-хо! Получил твоё письмо! Держи зимний подарок от меня.",
                rollFallbackGifts()
            );
            return;
        }

        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            WishDecision decision = callGeminiAi(player.getName(), wishText, apiKey);
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (decision == null) {
                    enqueueDelivery(
                        player, containerInv, boxLoc, readyAtMs,
                        "Хо-хо-хо! Вьюга заглушила радио на Северном полюсе, так что держи мой фирменный подарок!",
                        rollFallbackGifts()
                    );
                } else {
                    enqueueDelivery(player, containerInv, boxLoc, readyAtMs, decision.reply, decision.items);
                }
            });
        });
    }

    private void enqueueDelivery(
        Player player,
        Inventory containerInv,
        Location boxLoc,
        long readyAtMs,
        String reply,
        List<ItemStack> gifts
    ) {
        pendingDeliveries.add(new PendingDelivery(player, containerInv, boxLoc, readyAtMs, reply, gifts));
    }

    public void tickDeliveryQueue() {
        if (pendingDeliveries.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        double clusterRadius = config.getSantaClusterRadius();
        double clusterR2 = clusterRadius * clusterRadius;

        // Drop entries whose player logged off and had no container target
        pendingDeliveries.removeIf(pd -> pd.containerInv == null && (pd.player == null || !pd.player.isOnline()));

        for (int i = 0; i < pendingDeliveries.size(); i++) {
            PendingDelivery anchor = pendingDeliveries.get(i);
            if (now < anchor.readyAtMs) {
                continue;
            }
            Location anchorLoc = anchor.resolveFocus();
            if (anchorLoc == null || anchorLoc.getWorld() == null) {
                continue;
            }
            World w = anchorLoc.getWorld();
            if (config.isSantaNightOnly() && !isSantaNight(w)) {
                continue;
            }
            if (hasActiveSantaNear(w, anchorLoc, clusterR2)) {
                continue;
            }

            // Batch ALL queued deliveries within cluster-radius into ONE Santa sleigh run!
            List<PendingDelivery> batch = new ArrayList<>();
            batch.add(anchor);
            for (int j = 0; j < pendingDeliveries.size(); j++) {
                if (j == i) {
                    continue;
                }
                PendingDelivery cand = pendingDeliveries.get(j);
                Location candLoc = cand.resolveFocus();
                if (candLoc != null && candLoc.getWorld() == w && candLoc.distanceSquared(anchorLoc) <= clusterR2) {
                    batch.add(cand);
                }
            }
            pendingDeliveries.removeAll(batch);

            List<SantaSleighSequence.DeliveryStop> stops = new ArrayList<>();
            for (PendingDelivery pd : batch) {
                stops.add(new SantaSleighSequence.DeliveryStop(
                    pd.player,
                    pd.boxLoc,
                    () -> deliverGift(pd.player, pd.containerInv, pd.boxLoc, pd.reply, pd.gifts)
                ));
            }
            launchSleighStops(stops);
            return; // Launch at most one new sleigh per tick
        }
    }

    private boolean hasActiveSantaNear(World w, Location loc, double r2) {
        for (SantaSleighSequence seq : activeSequences) {
            Location a = seq.getCurrentAnchor();
            if (a != null && a.getWorld() == w && a.distanceSquared(loc) <= r2) {
                return true;
            }
        }
        return false;
    }

    private boolean launchSleighStops(List<SantaSleighSequence.DeliveryStop> stops) {
        if (stops.isEmpty()) {
            return false;
        }
        final SantaSleighSequence[] holder = new SantaSleighSequence[1];
        SantaSleighSequence seq = new SantaSleighSequence(
            plugin,
            this,
            stops,
            () -> activeSequences.remove(holder[0])
        );
        holder[0] = seq;
        if (seq.start()) {
            activeSequences.add(seq);
            return true;
        }
        for (SantaSleighSequence.DeliveryStop stop : stops) {
            if (stop.onDeliver != null) {
                stop.onDeliver.run();
            }
        }
        return false;
    }

    private WishDecision callGeminiAi(String playerName, String wishText, String apiKey) {
        try {
            String model = config.getGeminiModel();
            int maxItems = config.getSantaMaxGiftItems();
            int maxAmt = config.getSantaMaxItemAmount();
            int maxRare = config.getSantaMaxRareAmount();
            String systemPrompt = "Ты — добрый и остроумный Дед Мороз на дружном Minecraft-сервере. "
                + "Игрок " + playerName + " написал тебе письмо с пожеланием. "
                + "Ответь СТРОГО валидным JSON без markdown-обёртки в формате: "
                + "{\"reply\":\"короткий добрый ответ на русском (1-2 предложения)\","
                + "\"items\":[{\"material\":\"MINECRAFT_MATERIAL_NAME\",\"amount\":число}]}. "
                + "Правила баланса: максимум " + maxItems + " предметов, обычных до " + maxAmt + ", "
                + "редких (DIAMOND, EMERALD, GOLD_INGOT, GOLDEN_APPLE) до " + maxRare + ". "
                + "СТРОГО ЗАПРЕЩЕНЫ: BEDROCK, BARRIER, COMMAND_BLOCK, SPAWNER, ELYTRA, NETHERITE_*, "
                + "TOTEM_OF_UNDYING, BEACON, NETHER_STAR, DRAGON_EGG, ENCHANTED_GOLDEN_APPLE, MACE, HEAVY_CORE. "
                + "Если игрок просит читерскую имбу или грубит — мягко пошути в reply и подари COAL (1-4 шт.) и/или COOKIE (4 шт.). "
                + "Используй только настоящие Bukkit Material имена в ВЕРХНЕМ_РЕГИСТРЕ (например: COOKIE, QUARTZ_BLOCK, SNOWBALL, FIREWORK_ROCKET, IRON_INGOT, SPRUCE_LOG).";

            String userPrompt = "Письмо игрока: " + wishText;
            String reqBody = "{\"contents\":[{\"role\":\"user\",\"parts\":[{\"text\":"
                + jsonQuote(systemPrompt + "\n\n" + userPrompt) + "}]}],"
                + "\"generationConfig\":{\"temperature\":0.7,\"maxOutputTokens\":300,"
                + "\"responseMimeType\":\"application/json\","
                + "\"thinkingConfig\":{\"thinkingBudget\":0}}}";

            String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                + model + ":generateContent?key=" + apiKey;

            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(reqBody, StandardCharsets.UTF_8))
                .build();

            HttpResponse<String> resp = null;
            for (int attempt = 0; attempt < 2; attempt++) {
                try {
                    resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                    int sc = resp.statusCode();
                    if (sc != 503 && sc != 429) {
                        break;
                    }
                } catch (IOException timeoutOrIo) {
                    if (attempt == 1) {
                        throw timeoutOrIo;
                    }
                }
                if (attempt == 0) {
                    Thread.sleep(700L);
                }
            }
            if (resp == null || resp.statusCode() < 200 || resp.statusCode() >= 300) {
                plugin.getLogger().warning("[WinterEvent] Santa AI HTTP " + (resp == null ? -1 : resp.statusCode()));
                return null;
            }
            String outerText = extractJsonString(resp.body(), "text");
            if (outerText == null || outerText.isBlank()) {
                return null;
            }
            String cleaned = outerText.trim();
            if (cleaned.startsWith("```")) {
                cleaned = cleaned.replaceAll("^```[a-zA-Z]*\\s*", "").replaceAll("\\s*```$", "").trim();
            }
            String reply = extractJsonString(cleaned, "reply");
            if (reply == null || reply.isBlank()) {
                reply = "Хо-хо-хо! Получил твоё письмо, держи подарок!";
            }
            List<ItemStack> items = parseAndSanitizeItems(cleaned, maxItems, maxAmt, maxRare);
            if (items.isEmpty()) {
                items = rollFallbackGifts();
            }
            return new WishDecision(reply, items);
        } catch (Throwable t) {
            plugin.getLogger().warning("[WinterEvent] Santa AI error: " + t.getMessage());
            return null;
        }
    }

    private List<ItemStack> parseAndSanitizeItems(String json, int maxItems, int maxAmt, int maxRare) {
        List<ItemStack> out = new ArrayList<>();
        Set<String> extraBlacklist = config.getSantaBlacklist();

        Matcher m = ITEMS_OBJ_PATTERN.matcher(json);
        while (m.find() && out.size() < maxItems) {
            addValidatedItem(out, m.group(1), m.group(2), maxAmt, maxRare, extraBlacklist);
        }
        if (out.isEmpty()) {
            Matcher m2 = ITEMS_OBJ_REV_PATTERN.matcher(json);
            while (m2.find() && out.size() < maxItems) {
                addValidatedItem(out, m2.group(2), m2.group(1), maxAmt, maxRare, extraBlacklist);
            }
        }
        return out;
    }

    private static void addValidatedItem(
        List<ItemStack> out,
        String rawMat,
        String rawAmt,
        int maxAmt,
        int maxRare,
        Set<String> extraBlacklist
    ) {
        if (rawMat == null) {
            return;
        }
        String key = rawMat.trim().toUpperCase(Locale.ROOT);
        if (key.startsWith("MINECRAFT:")) {
            key = key.substring("MINECRAFT:".length());
        }
        if (isBlockedMaterial(key, extraBlacklist)) {
            return;
        }
        Material mat = Material.matchMaterial(key);
        if (mat == null || mat == Material.AIR || !mat.isItem()) {
            return;
        }
        int amt;
        try {
            amt = Integer.parseInt(rawAmt);
        } catch (NumberFormatException ignored) {
            return;
        }
        if (amt <= 0) {
            return;
        }
        int cap = RARE_MATERIALS.contains(key) ? Math.min(maxRare, maxAmt) : maxAmt;
        cap = Math.min(cap, Math.max(1, mat.getMaxStackSize()));
        out.add(new ItemStack(mat, Math.min(amt, cap)));
    }

    private static boolean isBlockedMaterial(String key, Set<String> extraBlacklist) {
        if (HARD_BLOCKED.contains(key) || extraBlacklist.contains(key)) {
            return true;
        }
        return key.startsWith("NETHERITE_")
            || key.endsWith("_SPAWN_EGG")
            || key.startsWith("COMMAND_")
            || key.startsWith("STRUCTURE_");
    }

    private void deliverGift(Player player, Inventory containerInv, Location fxLoc, String reply, List<ItemStack> gifts) {
        boolean putInBox = false;
        if (containerInv != null && fxLoc != null && fxLoc.getWorld() != null) {
            for (ItemStack gift : gifts) {
                Map<Integer, ItemStack> leftover = containerInv.addItem(gift);
                if (leftover.isEmpty()) {
                    putInBox = true;
                } else {
                    for (ItemStack rem : leftover.values()) {
                        giveOrDrop(player, rem);
                    }
                }
            }
            playMagicEffect(fxLoc);
        } else {
            for (ItemStack gift : gifts) {
                giveOrDrop(player, gift);
            }
            if (player.isOnline()) {
                playMagicEffect(player.getLocation().add(0, 1.2, 0));
            }
        }
        if (player.isOnline()) {
            player.sendMessage("§c[Дед Мороз] §f" + reply);
            if (putInBox) {
                player.sendMessage("§7(Подарок уже ждёт внутри твоего сундука/бочки!)");
            }
        }
        String giftSummary = formatGiftSummary(gifts);
        appendWishLog("SANTA -> " + player.getName(), "gift", reply + " | " + giftSummary);
        notifyAdmins("§c[Ответ Деда Мороза -> §e" + player.getName() + "§c] §f" + reply + " §7[" + giftSummary + "]");
    }

    private static String formatGiftSummary(List<ItemStack> gifts) {
        if (gifts == null || gifts.isEmpty()) {
            return "none";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < gifts.size(); i++) {
            ItemStack item = gifts.get(i);
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(item.getType().name()).append(" x").append(item.getAmount());
        }
        return sb.toString();
    }

    private static void giveOrDrop(Player player, ItemStack item) {
        if (!player.isOnline()) {
            return;
        }
        Map<Integer, ItemStack> leftover = player.getInventory().addItem(item);
        for (ItemStack rem : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), rem);
        }
    }

    private static List<ItemStack> rollFallbackGifts() {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        List<ItemStack> gifts = new ArrayList<>();
        gifts.add(new ItemStack(Material.COOKIE, rng.nextInt(4, 13)));
        gifts.add(new ItemStack(Material.SNOWBALL, rng.nextInt(8, 17)));
        int bonus = rng.nextInt(4);
        if (bonus == 0) {
            gifts.add(new ItemStack(Material.IRON_INGOT, rng.nextInt(2, 6)));
        } else if (bonus == 1) {
            gifts.add(new ItemStack(Material.FIREWORK_ROCKET, rng.nextInt(3, 8)));
        } else if (bonus == 2) {
            gifts.add(new ItemStack(Material.SWEET_BERRIES, rng.nextInt(6, 13)));
        } else {
            gifts.add(new ItemStack(Material.DIAMOND, 1));
        }
        return gifts;
    }

    public boolean spawnSantaVisit(Player target) {
        if (target == null || !target.isOnline()) {
            return false;
        }
        List<SantaSleighSequence.DeliveryStop> stops = List.of(
            new SantaSleighSequence.DeliveryStop(
                target,
                null,
                () -> deliverGift(
                    target,
                    null,
                    null,
                    "Хо-хо-хо, §e" + target.getName() + "§f! Я прилетел с зимним подарком!",
                    rollFallbackGifts()
                )
            )
        );
        return launchSleighStops(stops);
    }

    public void teleportRetainingPassengers(Entity vehicle, Location dest) {
        if (vehicle == null || !vehicle.isValid() || dest == null) {
            return;
        }
        try {
            Class<?> flagClass = Class.forName("io.papermc.paper.entity.TeleportFlag");
            Class<?> stateClass = Class.forName("io.papermc.paper.entity.TeleportFlag$EntityState");
            Object retain = stateClass.getField("RETAIN_PASSENGERS").get(null);
            Object flagArray = java.lang.reflect.Array.newInstance(flagClass, 1);
            java.lang.reflect.Array.set(flagArray, 0, retain);
            Entity.class.getMethod("teleport", Location.class, flagArray.getClass())
                .invoke(vehicle, dest, flagArray);
            return;
        } catch (Throwable ignored) {
        }
        vehicle.teleport(dest);
    }

    public LivingEntity spawnSantaEntity(World w, Location spawnLoc) {
        LivingEntity santa = spawnMannequinIfSupported(w, spawnLoc);
        boolean isMannequin = (santa != null);
        if (santa == null) {
            Entity ent = w.spawnEntity(spawnLoc, EntityType.ZOMBIE);
            if (!(ent instanceof Zombie zombie)) {
                return null;
            }
            zombie.setAdult();
            santa = zombie;
        }

        santa.addScoreboardTag(SANTA_TAG);
        santa.setCustomName("§cДед Мороз");
        santa.setCustomNameVisible(true);
        santa.setAI(false);
        santa.setGravity(false);
        santa.setInvulnerable(true);
        santa.setSilent(true);
        santa.setRemoveWhenFarAway(true);

        boolean hasSkin = isMannequin && applySantaMannequinStyle(santa);
        if (!hasSkin) {
            EntityEquipment eq = santa.getEquipment();
            if (eq != null) {
                eq.setHelmet(dyedLeather(Material.LEATHER_HELMET, Color.RED));
                eq.setChestplate(dyedLeather(Material.LEATHER_CHESTPLATE, Color.RED));
                eq.setLeggings(dyedLeather(Material.LEATHER_LEGGINGS, Color.RED));
                eq.setBoots(dyedLeather(Material.LEATHER_BOOTS, Color.WHITE));
            }
        }
        return santa;
    }

    private LivingEntity spawnMannequinIfSupported(World w, Location loc) {
        try {
            EntityType mannequinType = EntityType.valueOf("MANNEQUIN");
            Entity ent = w.spawnEntity(loc, mannequinType);
            if (ent instanceof LivingEntity living) {
                try {
                    living.getClass().getMethod("setImmovable", boolean.class).invoke(living, true);
                } catch (Throwable ignored) {
                }
                return living;
            }
            if (ent != null) {
                ent.remove();
            }
        } catch (Throwable ignored) {
            // Older server (pre-1.21.9 / pre-26.x) without MANNEQUIN entity type
        }
        return null;
    }

    private boolean applySantaMannequinStyle(LivingEntity mannequin) {
        // Hide the default gray "NPC" subtitle (Paper 26.3 uses setDescription(null) + hide_description:1b)
        try {
            Class<?> mqClass = Class.forName("org.bukkit.entity.Mannequin");
            Class<?> compClass = Class.forName("net.kyori.adventure.text.Component");
            mqClass.getMethod("setDescription", compClass).invoke(mannequin, (Object) null);
        } catch (Throwable ignored) {
        }
        try {
            plugin.getServer().dispatchCommand(
                plugin.getServer().getConsoleSender(),
                "data merge entity " + mannequin.getUniqueId() + " {hide_description:1b}"
            );
        } catch (Throwable ignored) {
        }
        try {
            // Paper 1.21.9+ / 26.x: invoke methods on PUBLIC interfaces (not package-private Impl classes!)
            Class<?> mqClass = Class.forName("org.bukkit.entity.Mannequin");
            Class<?> propClass = Class.forName("com.destroystokyo.paper.profile.ProfileProperty");
            Object prop = propClass.getConstructor(String.class, String.class, String.class)
                .newInstance("textures", SANTA_TEX_VALUE, SANTA_TEX_SIG);

            Class<?> rpClass = Class.forName("io.papermc.paper.datacomponent.item.ResolvableProfile");
            Class<?> builderClass = Class.forName("io.papermc.paper.datacomponent.item.ResolvableProfile$Builder");
            Object builder = rpClass.getMethod("resolvableProfile").invoke(null);
            builderClass.getMethod("name", String.class).invoke(builder, "Santa");
            builderClass.getMethod("addProperty", propClass).invoke(builder, prop);
            Object profile = builderClass.getMethod("build").invoke(builder);

            mqClass.getMethod("setProfile", rpClass).invoke(mannequin, profile);
            return true;
        } catch (Throwable t) {
            plugin.getLogger().warning("[WinterEvent] Mannequin ResolvableProfile failed: " + t.getMessage());
        }
        try {
            // Fallback: vanilla /data merge entity (silent since send_command_feedback is false)
            String cmd = "data merge entity " + mannequin.getUniqueId()
                + " {hide_description:1b,profile:{name:\"Santa\",properties:[{name:\"textures\",value:\""
                + SANTA_TEX_VALUE + "\",signature:\"" + SANTA_TEX_SIG + "\"}]}}";
            boolean ok = plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(), cmd);
            if (ok) {
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public List<String> readRecentWishes(int maxLines) {
        if (!wishesFile.exists()) {
            return Collections.emptyList();
        }
        try {
            List<String> all = Files.readAllLines(wishesFile.toPath(), StandardCharsets.UTF_8);
            if (all.size() <= maxLines) {
                return all;
            }
            return all.subList(all.size() - maxLines, all.size());
        } catch (IOException ignored) {
            return Collections.emptyList();
        }
    }

    private void appendWishLog(String playerName, String source, String text) {
        try {
            File parent = wishesFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            String line = "[" + LocalDateTime.now().format(TS_FMT) + "] (" + source + ") "
                + playerName + ": " + text + System.lineSeparator();
            Files.writeString(
                wishesFile.toPath(),
                line,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND
            );
        } catch (IOException ignored) {
        }
    }

    private void notifyAdmins(String msg) {
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            if (p.isOp() || p.hasPermission("winterevent.admin")) {
                p.sendMessage(msg);
            }
        }
    }

    private static void playMagicEffect(Location loc) {
        if (loc == null || loc.getWorld() == null) {
            return;
        }
        World w = loc.getWorld();
        w.spawnParticle(Particle.SNOWFLAKE, loc.getX(), loc.getY(), loc.getZ(), 28, 0.6, 0.6, 0.6, 0.04);
        w.playSound(loc, Sound.BLOCK_NOTE_BLOCK_CHIME, 1.0f, 1.25f);
    }

    private static ItemStack dyedLeather(Material mat, Color color) {
        ItemStack stack = new ItemStack(mat, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta instanceof LeatherArmorMeta lam) {
            lam.setColor(color);
            stack.setItemMeta(lam);
        }
        return stack;
    }

    private static boolean matchesAny(String text, List<String> keywords) {
        if (text == null || text.isBlank()) {
            return false;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        for (String kw : keywords) {
            if (kw != null && !kw.isBlank() && lower.contains(kw.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private static String jsonQuote(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
        return sb.toString();
    }

    private static String extractJsonString(String json, String key) {
        String needle = "\"" + key + "\"";
        int idx = json.indexOf(needle);
        if (idx < 0) {
            return null;
        }
        int colon = json.indexOf(':', idx + needle.length());
        if (colon < 0) {
            return null;
        }
        int start = colon + 1;
        while (start < json.length() && Character.isWhitespace(json.charAt(start))) {
            start++;
        }
        if (start >= json.length() || json.charAt(start) != '"') {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        boolean esc = false;
        for (int i = start + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (esc) {
                switch (c) {
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case 'u' -> {
                        if (i + 4 < json.length()) {
                            String hex = json.substring(i + 1, i + 5);
                            try {
                                sb.append((char) Integer.parseInt(hex, 16));
                                i += 4;
                            } catch (NumberFormatException ignored) {
                            }
                        }
                    }
                    default -> sb.append(c);
                }
                esc = false;
            } else if (c == '\\') {
                esc = true;
            } else if (c == '"') {
                return sb.toString();
            } else {
                sb.append(c);
            }
        }
        return null;
    }

    private record WishDecision(String reply, List<ItemStack> items) {}

    private static final class PendingDelivery {
        final Player player;
        final Inventory containerInv;
        final Location boxLoc;
        final long readyAtMs;
        final String reply;
        final List<ItemStack> gifts;

        PendingDelivery(Player player, Inventory containerInv, Location boxLoc, long readyAtMs, String reply, List<ItemStack> gifts) {
            this.player = player;
            this.containerInv = containerInv;
            this.boxLoc = boxLoc;
            this.readyAtMs = readyAtMs;
            this.reply = reply;
            this.gifts = gifts;
        }

        Location resolveFocus() {
            if (boxLoc != null && boxLoc.getWorld() != null) {
                return boxLoc.clone();
            }
            if (player != null && player.isOnline()) {
                return player.getLocation();
            }
            return null;
        }
    }
}
