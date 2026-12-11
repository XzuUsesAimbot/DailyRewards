package dev.xzudev.dailyrewards;

import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

record Visuals(boolean animate, int interval, int period, boolean glint, List<String> palettes,
               Sound sound, boolean playSound, boolean particles, int count) {
    private static final MiniMessage MM = MiniMessage.miniMessage();

    static Visuals load(YamlConfiguration y) {
        String[] names = {"claimed", "ready", "locked", "grand"};
        String[] defaults = {"#ffab30:#fff38a:#ffab30", "#ff687e:#ffdf64:#69ffa4:#68ccff:#c58aff:#ff687e", "#82bcff:#b796ff:#82bcff", "#ffd35d:#ff96c6:#c28aff:#ffd35d"};
        for (int i = 0; i < names.length; i++) {
            String key = "visuals.colors." + names[i];
            String value = y.getString(key, defaults[i]);
            if (!value.matches("#[0-9a-fA-F]{6}(:#[0-9a-fA-F]{6}){1,7}")) throw new IllegalArgumentException(key + " requires 2..8 colon-separated RGB colors");
            defaults[i] = value;
        }
        var key = NamespacedKey.fromString(y.getString("visuals.claim-sound", "minecraft:entity.player.levelup"));
        Sound sound = key == null ? null : Registry.SOUNDS.get(key);
        if (sound == null) throw new IllegalArgumentException("Unknown visuals.claim-sound");
        return new Visuals(flag(y,"animate"), integer(y,"interval-ticks",4,3,20), integer(y,"cycle-ticks",100,40,1200), flag(y,"glint"), List.of(defaults), sound, flag(y,"sound-enabled"), flag(y,"particles-enabled"), integer(y,"particle-count",6,1,16));
    }

    private static boolean flag(YamlConfiguration y, String name) {
        String key = "visuals." + name;
        if (y.contains(key) && !y.isBoolean(key)) throw new IllegalArgumentException(key + " requires true or false");
        return y.getBoolean(key,true);
    }
    private static int integer(YamlConfiguration y, String name, int fallback, int min, int max) {
        String key = "visuals." + name;
        int n = y.getInt(key,fallback);
        if ((y.contains(key) && !y.isInt(key)) || n < min || n > max) throw new IllegalArgumentException(key + " must be " + min + ".." + max);
        return n;
    }

    Component title(int day, boolean claimed, boolean ready, int tick) {
        String palette = palettes.get(day == 7 ? 3 : claimed ? 0 : ready ? 1 : 2);
        double phase = animate ? Math.sin(2 * Math.PI * tick / period) : 0;
        String label = (claimed ? "✓ " : "") + "Day " + day + (day == 7 ? " • Grand Reward" : " • Daily Reward");
        return MM.deserialize("<!italic><bold><gradient:" + palette + ":" + String.format(Locale.ROOT,"%.4f", phase) + "><label>", Placeholder.unparsed("label",label));
    }

    void celebrate(Player p) {
        if (playSound) p.playSound(p.getLocation(),sound,0.55f,1.25f);
        if (particles) p.spawnParticle(Particle.END_ROD,p.getLocation().add(0,1,0),count,0.25,0.3,0.25,0.015);
    }
}
