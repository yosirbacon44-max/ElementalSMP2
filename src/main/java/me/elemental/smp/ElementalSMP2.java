
package me.elemental.smp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.Random;

public class ElementalSMP2 extends JavaPlugin implements Listener {

    private final String[] elements = {"Air", "Earth", "Water", "Fire"};
    private final Random random = new Random();
    private NamespacedKey energyKey;

    private String path(Player p) {
        return "players." + p.getUniqueId();
    }

    private String profileTitle() {
        return ChatColor.DARK_AQUA + "Elemental Profile";
    }

    private String adminTitle() {
        return ChatColor.DARK_RED + "Elemental Admin Panel";
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        energyKey = new NamespacedKey(this, "energy_bottle");
        Bukkit.getPluginManager().registerEvents(this, this);
        registerRecipe();
        getLogger().info("ElementalSMP2 enabled!");
    }

    @Override
    public void onDisable() {
        saveConfig();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();

        if (!getConfig().contains(path(p) + ".element")) {
            getConfig().set(path(p) + ".energy", 0);
            getConfig().set(path(p) + ".kills", 0);
            saveConfig();
            startRoll(p);
        } else {
            p.sendMessage(ChatColor.AQUA + "Your element: "
                    + getConfig().getString(path(p) + ".element"));
        }
    }

    private ChatColor color(String element) {
        switch (element.toLowerCase()) {
            case "fire": return ChatColor.RED;
            case "water": return ChatColor.BLUE;
            case "earth": return ChatColor.GREEN;
            case "air": return ChatColor.AQUA;
            default: return ChatColor.WHITE;
        }
    }

    private void startRoll(Player p) {
        p.sendMessage(ChatColor.GOLD + "Your elemental journey begins!");
        rollStep(p, 0, 24);
    }

    private void rollStep(Player p, int step, int total) {
        if (!p.isOnline()) return;

        if (step >= total) {
            String chosen = elements[random.nextInt(elements.length)];
            getConfig().set(path(p) + ".element", chosen);
            saveConfig();

            p.sendTitle(color(chosen) + chosen.toUpperCase(),
                    ChatColor.GOLD + "YOUR ELEMENT HAS BEEN CHOSEN!",
                    10, 70, 20);

            p.playSound(p.getLocation(),
                    Sound.UI_TOAST_CHALLENGE_COMPLETE, 1, 1);

            p.spawnParticle(Particle.END_ROD,
                    p.getLocation().add(0, 1, 0),
                    40, 0.6, 0.8, 0.6, 0.05);

            p.sendMessage(ChatColor.GOLD + "You are now a "
                    + chosen + " elemental!");
            return;
        }

        String current = elements[random.nextInt(elements.length)];

        p.sendTitle(color(current) + current.toUpperCase(),
                ChatColor.GRAY + "Discovering your element...",
                0, 5, 0);

        p.playSound(p.getLocation(),
                Sound.BLOCK_NOTE_BLOCK_HAT, 0.5f, 1.5f);

        long delay = 2L + (step / 3L);

        Bukkit.getScheduler().runTaskLater(this,
                () -> rollStep(p, step + 1, total), delay);
    }

    private ItemStack createBottle() {
        ItemStack item = new ItemStack(Material.EXPERIENCE_BOTTLE);
        ItemMeta meta = item.getItemMeta();

        meta.setDisplayName(ChatColor.LIGHT_PURPLE
                + "" + ChatColor.BOLD + "Elemental Energy");

        meta.setLore(Arrays.asList(
                ChatColor.GRAY + "A bottle filled with elemental energy.",
                ChatColor.YELLOW + "Right-click to consume."
        ));

        meta.getPersistentDataContainer().set(
                energyKey, PersistentDataType.BYTE, (byte) 1);

        item.setItemMeta(meta);
        return item;
    }

    private void registerRecipe() {
        ShapedRecipe recipe = new ShapedRecipe(
                new NamespacedKey(this, "elemental_energy"),
                createBottle());

        recipe.shape(" G ", "BAB", " G ");
        recipe.setIngredient('G', Material.GLASS_BOTTLE);
        recipe.setIngredient('B', Material.GLOWSTONE_DUST);
        recipe.setIngredient('A', Material.AMETHYST_SHARD);

        Bukkit.addRecipe(recipe);
    }

    private void addEnergy(Player p, int amount) {
        String key = path(p) + ".energy";
        int current = getConfig().getInt(key);

        getConfig().set(key, current + amount);
        saveConfig();

        p.sendMessage(ChatColor.LIGHT_PURPLE
                + "+" + amount + " Elemental Energy!");
    }

    @EventHandler
    public void onBottleUse(PlayerInteractEvent event) {
        ItemStack item = event.getItem();

        if (item == null || !item.hasItemMeta()) return;

        if (!item.getItemMeta().getPersistentDataContainer()
                .has(energyKey, PersistentDataType.BYTE)) return;

        event.setCancelled(true);

        Player p = event.getPlayer();
        addEnergy(p, 1);

        if (item.getAmount() > 1) {
            item.setAmount(item.getAmount() - 1);
        } else {
            p.getInventory().setItemInMainHand(null);
        }

        p.playSound(p.getLocation(),
                Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1, 1);

        p.spawnParticle(Particle.END_ROD,
                p.getLocation().add(0, 1, 0),
                15, 0.4, 0.5, 0.4, 0.03);
    }

    @EventHandler
    public void onKill(PlayerDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null) return;

        String key = path(killer) + ".kills";
        getConfig().set(key, getConfig().getInt(key) + 1);

        addEnergy(killer, 1);
    }

    private void setItem(Inventory inv, int slot,
                         Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        meta.setDisplayName(name);
        meta.setLore(Arrays.asList(lore));

        item.setItemMeta(meta);
        inv.setItem(slot, item);
    }

    private void openProfile(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, profileTitle());

        String element = getConfig().getString(
                path(p) + ".element", "Unknown");

        setItem(inv, 11, Material.NETHER_STAR,
                color(element) + element + " Element",
                ChatColor.GRAY + "Your permanent element.");

        setItem(inv, 13, Material.EXPERIENCE_BOTTLE,
                ChatColor.LIGHT_PURPLE + "Elemental Energy",
                ChatColor.GRAY + "Energy: "
                        + getConfig().getInt(path(p) + ".energy"));

        setItem(inv, 15, Material.GOLD_INGOT,
                ChatColor.GOLD + "Statistics",
                ChatColor.GRAY + "Kills: "
                        + getConfig().getInt(path(p) + ".kills"));

        p.openInventory(inv);
    }

    private void openAdmin(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, adminTitle());

        setItem(inv, 11, Material.EXPERIENCE_BOTTLE,
                ChatColor.LIGHT_PURPLE + "Give Yourself 10 Energy",
                ChatColor.GRAY + "Click to receive 10 energy.");

        setItem(inv, 15, Material.BOOK,
                ChatColor.YELLOW + "Admin Commands",
                ChatColor.GRAY + "/element energy <player> <amount>",
                ChatColor.GRAY + "/element set <player> <element>");

        p.openInventory(inv);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String title = event.getView().getTitle();

        if (!title.equals(profileTitle())
                && !title.equals(adminTitle())) return;

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player)) return;

        Player p = (Player) event.getWhoClicked();

        if (title.equals(adminTitle()) && event.getRawSlot() == 11) {
            if (!p.hasPermission("elementalsmp.admin")) return;
            addEnergy(p, 10);
            p.closeInventory();
        }
    }

    @Override
    public boolean onCommand(CommandSender sender,
                             Command command,
                             String label,
                             String[] args) {

        if (!command.getName().equalsIgnoreCase("element")) return false;

        if (args.length == 0) {
            if (sender instanceof Player) openProfile((Player) sender);
            else sender.sendMessage("Use /element help");
            return true;
        }

        if (args[0].equalsIgnoreCase("help")) {
            sender.sendMessage(ChatColor.AQUA + "===== ELEMENTAL SMP =====");
            sender.sendMessage("/element");
            sender.sendMessage("/element admin");
            sender.sendMessage("/element energy <player> <amount>");
            sender.sendMessage("/element set <player> <element>");
            return true;
        }

        if (args[0].equalsIgnoreCase("admin")) {
            if (!(sender instanceof Player)) return true;
            if (!sender.hasPermission("elementalsmp.admin")) {
                sender.sendMessage(ChatColor.RED + "No permission!");
                return true;
            }
            openAdmin((Player) sender);
            return true;
        }

        if (!sender.hasPermission("elementalsmp.admin")) {
            sender.sendMessage(ChatColor.RED + "No permission!");
            return true;
        }

        if (args[0].equalsIgnoreCase("energy") && args.length == 3) {
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Player not found!");
                return true;
            }

            try {
                int amount = Integer.parseInt(args[2]);
                if (amount <= 0) {
                    sender.sendMessage(ChatColor.RED + "Amount must be positive!");
                    return true;
                }

                addEnergy(target, amount);
                sender.sendMessage(ChatColor.GREEN + "Energy given!");
            } catch (NumberFormatException e) {
                sender.sendMessage(ChatColor.RED + "Invalid amount!");
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("set") && args.length == 3) {
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Player not found!");
                return true;
            }

            String chosen = null;

            for (String element : elements) {
                if (element.equalsIgnoreCase(args[2])) {
                    chosen = element;
                    break;
                }
            }

            if (chosen == null) {
                sender.sendMessage(ChatColor.RED
                        + "Choose Air, Earth, Water or Fire!");
                return true;
            }

            getConfig().set(path(target) + ".element", chosen);
            saveConfig();

            target.sendMessage(ChatColor.GOLD
                    + "Your element was changed to " + chosen + "!");

            sender.sendMessage(ChatColor.GREEN + "Element changed!");
            return true;
        }

        sender.sendMessage(ChatColor.RED
                + "Unknown command. Use /element help");
        return true;
    }
}
