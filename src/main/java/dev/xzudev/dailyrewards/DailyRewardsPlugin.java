package dev.xzudev.dailyrewards;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

public final class DailyRewardsPlugin extends JavaPlugin implements Listener {
    private Settings settings;
    private ClaimStore store;
    private final Map<UUID, Menu> open = new HashMap<>();
    private BukkitTask ticker;

    @Override public void onEnable() {
        try {
            saveDefaultConfig();
            settings = Settings.load(new File(getDataFolder(), "config.yml"));
            store = new ClaimStore(getDataFolder().toPath().resolve("claims"));
        } catch (Exception ex) {
            getLogger().log(Level.SEVERE, "Cannot initialize rewards", ex);
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        Bukkit.getPluginManager().registerEvents(this, this);
    }

    @Override public void onDisable() { closeMenus(); }

    private void closeMenus() {
        for (Menu menu : List.copyOf(open.values())) menu.stop();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof Menu) p.closeInventory();
        }
    }

    private void message(CommandSender sender, String key, long remaining) {
        sender.sendMessage(settings.text("messages." + key, remaining));
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("dailyrewards.admin.reload")) message(sender, "denied", 0);
            else try {
                var candidate = Settings.load(new File(getDataFolder(), "config.yml"));
                closeMenus();
                settings = candidate;
                message(sender, "reloaded", 0);
            } catch (Exception ex) {
                getLogger().log(Level.WARNING, "Invalid reward configuration", ex);
                message(sender, "invalid", 0);
            }
        } else if (args.length != 0) message(sender, "usage", 0);
        else if (!(sender instanceof Player p)) message(sender, "player-only", 0);
        else if (!p.hasPermission("dailyrewards.claim")) message(p, "denied", 0);
        else try {
            var menu = new Menu(p.getUniqueId(), store.read(p.getUniqueId()));
            p.openInventory(menu.inventory);
            if (p.getOpenInventory().getTopInventory() == menu.inventory) menu.start();
        } catch (IOException ex) { storageFailure(p, ex); }
        return true;
    }

    private void storageFailure(Player p, IOException ex) {
        getLogger().log(Level.SEVERE, "Claim storage failure for " + p.getUniqueId(), ex);
        message(p, "unavailable", 0);
    }

    private static Component plain(Component component) {
        return component.decoration(TextDecoration.ITALIC,false);
    }

    private final class Menu implements InventoryHolder {
        final UUID owner;
        final Inventory inventory;
        ClaimStore.Progress progress;
        int tick;
        long shownSeconds = -1;
        int shownDays = -1, shownTick = -1;

        Menu(UUID owner, ClaimStore.Progress progress) {
            this.owner = owner;
            this.progress = progress;
            inventory = Bukkit.createInventory(this, 27, settings.text("gui.title", 0));
            ItemStack pane = pane(settings.border()), corner = pane(Material.PURPLE_STAINED_GLASS_PANE), center = pane(Material.YELLOW_STAINED_GLASS_PANE);
            for (int i = 0; i < 27; i++) {
                if (i >= 10 && i <= 16) continue;
                inventory.setItem(i, i == 4 || i == 22 ? center : i % 9 == 0 || i % 9 == 8 ? corner : pane);
            }
            refresh();
        }
        ItemStack pane(Material material) {
            var stack = new ItemStack(material);
            stack.editMeta(meta -> meta.displayName(plain(Component.empty())));
            return stack;
        }
        void start() {
            open.put(owner,this);
            if (ticker == null) startTicker();
        }
        void stop() {
            open.remove(owner,this);
            if (open.isEmpty() && ticker != null) { ticker.cancel(); ticker = null; }
        }
        int completed(long now) { return progress.completed(now, settings.cooldown(), settings.window()); }
        void refresh() {
            long now = System.currentTimeMillis(), time = progress.remaining(now,settings.cooldown());
            long seconds = time / 1000 + (time % 1000 == 0 ? 0 : 1);
            int days = completed(now);
            for (int day = 1; day <= 7; day++) {
                boolean countdown = day == days + 1 || (days == 7 && day == 1);
                if (shownDays == days && shownTick == tick && !(countdown && shownSeconds != seconds)) continue;
                int slot = 9 + day;
                if (shownDays == days && shownTick != tick && (shownSeconds == seconds || seconds > 0 && !countdown)) {
                    var current = inventory.getItem(slot);
                    if (current != null) {
                        var title = settings.visuals().title(day,day <= days,day == days + 1 && time == 0,tick);
                        if (!title.equals(current.getItemMeta().displayName())) {
                            current.editMeta(meta -> meta.displayName(title));
                            inventory.setItem(slot,current);
                        }
                        continue;
                    }
                }
                ItemStack icon = icon(day,days,time);
                if (!icon.equals(inventory.getItem(slot))) inventory.setItem(slot,icon);
            }
            shownDays = days; shownSeconds = seconds; shownTick = tick;
        }
        ItemStack icon(int day, int days, long time) {
            boolean claimed = day <= days, next = day == days + 1, ready = next && time == 0;
            var reward = settings.cycle().get(day - 1);
            var stack = ready ? new ItemStack(reward.material(), reward.quantity()) : new ItemStack(claimed ? Material.YELLOW_STAINED_GLASS_PANE : settings.locked());
            var visuals = settings.visuals();
            stack.editMeta(meta -> {
                meta.displayName(visuals.title(day,claimed,ready,tick));
                meta.setEnchantmentGlintOverride(ready && visuals.glint());
                var lines = new ArrayList<Component>();
                lines.add(plain(settings.text("gui.reward-line",time,day)));
                lines.add(plain(claimed ? Component.text("✓ Claimed",NamedTextColor.GOLD) : settings.text(ready ? "gui.available-name" : "gui.locked-name",time,day)));
                if (time > 0 && (next || (day == 1 && days == 7))) lines.add(plain(settings.text("gui.locked-line",time,day)));
                lines.add(plain(ready ? settings.text("gui.available-line",time,day) : Component.text(claimed ? "Already collected this cycle." : next ? "Return when the timer ends." : "Complete earlier days first.",NamedTextColor.GRAY)));
                meta.lore(lines);
            });
            return stack;
        }
        @Override public Inventory getInventory() { return inventory; }
    }

    private void startTicker() {
        var visuals = settings.visuals();
        int interval = visuals.animate() ? visuals.interval() : 20;
        ticker = Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Menu menu : open.values()) {
                if (visuals.animate()) menu.tick = (menu.tick + interval) % visuals.period();
                menu.refresh();
            }
        }, interval, interval);
    }

    @EventHandler public void close(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof Menu menu) menu.stop();
    }
    @EventHandler public void quit(PlayerQuitEvent event) {
        Menu menu = open.get(event.getPlayer().getUniqueId());
        if (menu != null) menu.stop();
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void click(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Menu menu)) return;
        boolean blocked = event.isCancelled();
        event.setCancelled(true);
        int day = event.getRawSlot() - 9;
        if (blocked || day < 1 || day > 7 || event.getClick() != ClickType.LEFT || !(event.getWhoClicked() instanceof Player p) || !p.isOnline() || open.get(p.getUniqueId()) != menu) return;
        if (!p.hasPermission("dailyrewards.claim")) { message(p, "denied", 0); return; }
        long now = System.currentTimeMillis();
        long time = menu.progress.remaining(now, settings.cooldown());
        if (time > 0) { message(p, "cooldown", time); return; }
        if (day != menu.completed(now) + 1) return;
        var inv = p.getInventory();
        var gift = settings.cycle().get(day - 1);
        var reward = new ItemStack(gift.material(), gift.quantity());
        var slots = inv.getStorageContents();
        int left = reward.getAmount();
        for (int i = 0; i < slots.length && left > 0; i++) {
            ItemStack stack = slots[i];
            if (stack == null || !stack.isSimilar(reward)) continue;
            int add = Math.min(left, Math.min(inv.getMaxStackSize(), stack.getMaxStackSize()) - stack.getAmount());
            if (add > 0) { slots[i] = stack.clone(); slots[i].setAmount(stack.getAmount() + add); left -= add; }
        }
        for (int i = 0; i < slots.length && left > 0; i++) {
            if (slots[i] != null && !slots[i].getType().isAir()) continue;
            int add = Math.min(left, Math.min(inv.getMaxStackSize(), reward.getMaxStackSize()));
            slots[i] = reward.clone(); slots[i].setAmount(add); left -= add;
        }
        if (left > 0) { message(p, "full", 0); return; }
        var committed = new ClaimStore.Progress(now, day);
        try {
            if (!store.read(menu.owner).equals(menu.progress)) throw new IOException("Claim record changed while menu was open");
            store.record(menu.owner, committed);
        } catch (IOException ex) { storageFailure(p, ex); return; }
        menu.progress = committed;
        inv.setStorageContents(slots);
        p.saveData();
        menu.refresh();
        p.sendMessage(settings.text("messages.claimed", 0, day));
        settings.visuals().celebrate(p);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void drag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Menu) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void transfer(InventoryMoveItemEvent event) {
        if (event.getSource().getHolder() instanceof Menu || event.getDestination().getHolder() instanceof Menu) event.setCancelled(true);
    }
}
