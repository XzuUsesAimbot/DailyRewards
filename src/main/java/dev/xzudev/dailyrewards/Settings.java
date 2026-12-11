package dev.xzudev.dailyrewards;

import java.io.File;
import java.util.*;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

record Settings(List<Reward> cycle, long cooldown, long window, Material border, Material locked, Map<String,String> templates, Visuals visuals) {
    record Reward(Material material, int quantity) {}
    private static final MiniMessage FORMAT = MiniMessage.miniMessage();

    static Settings load(File file) throws Exception {
        var yaml = new YamlConfiguration();
        yaml.load(file);
        var templates = new HashMap<String,String>();
        for (String key : List.of("gui.title", "gui.available-name", "gui.locked-name", "gui.reward-line", "gui.available-line", "gui.locked-line", "messages.denied", "messages.player-only", "messages.usage", "messages.claimed", "messages.full", "messages.cooldown", "messages.unavailable", "messages.reloaded", "messages.invalid")) {
            if (!yaml.isString(key) || yaml.getString(key).isBlank()) throw new IllegalArgumentException(key);
            templates.put(key, yaml.getString(key));
        }
        var cycle = new ArrayList<Reward>();
        var section = yaml.getConfigurationSection("cycle");
        if (yaml.contains("cycle") && (section == null || !section.getKeys(false).equals(Set.of("1","2","3","4","5","6","7")))) throw new IllegalArgumentException("cycle must list exactly days 1..7");
        if (section == null || yaml.contains("reward.material") || yaml.contains("reward.quantity")) reward(yaml,"reward");
        for (int day = 1; day <= 7; day++) cycle.add(reward(yaml, section == null ? "reward" : "cycle." + day));
        long cooldown = 1000L * number(yaml, "reward.cooldown-seconds", Integer.MAX_VALUE);
        long window = yaml.contains("reward.claim-window-seconds") ? 1000L * number(yaml, "reward.claim-window-seconds", Integer.MAX_VALUE) : cooldown;
        for (String name : List.of("visuals", "visuals.colors")) if (yaml.contains(name) && !yaml.isConfigurationSection(name)) throw new IllegalArgumentException(name + " must be a section");
        var candidate = new Settings(List.copyOf(cycle), cooldown, window, material(yaml, "gui.border"), material(yaml, "gui.locked-icon"), Map.copyOf(templates), Visuals.load(yaml));
        for (String key : templates.keySet()) candidate.text(key, cooldown);
        return candidate;
    }

    private static Reward reward(YamlConfiguration yaml, String key) {
        Material item = material(yaml,key + ".material");
        return new Reward(item,number(yaml,key + ".quantity",item.getMaxStackSize()));
    }

    private static int number(YamlConfiguration yaml, String key, int max) {
        int value = yaml.getInt(key);
        if (!yaml.isInt(key) || value < 1 || value > max) throw new IllegalArgumentException(key + " must be 1.." + max);
        return value;
    }

    private static Material material(YamlConfiguration yaml, String key) {
        if (!yaml.isString(key)) throw new IllegalArgumentException(key + " must name an item");
        Material m = Material.matchMaterial(yaml.getString(key, ""));
        if (m == null || !m.isItem() || m.isAir()) throw new IllegalArgumentException(key + " must name an item");
        return m;
    }

    Component text(String key, long millis) { return text(key, millis, 1); }

    Component text(String key, long millis, int day) {
        Reward reward = cycle.get(day - 1);
        long s = millis / 1000 + (millis % 1000 == 0 ? 0 : 1);
        return FORMAT.deserialize(templates.get(key), Placeholder.unparsed("day", Integer.toString(day)), Placeholder.unparsed("remaining", "%dh %02dm %02ds".formatted(s / 3600, s / 60 % 60, s % 60)), Placeholder.unparsed("quantity", Integer.toString(reward.quantity())), Placeholder.unparsed("material", reward.material().name().toLowerCase(Locale.ROOT).replace('_', ' ')));
    }
}
