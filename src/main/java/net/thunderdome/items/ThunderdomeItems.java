package net.thunderdome.items;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.entity.Entity;
import org.bukkit.GameMode;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public final class ThunderdomeItems extends JavaPlugin implements Listener, TabExecutor {

    public static final String PIERCING = "piercing_sword";
    public static final String PICKAXE = "advanced_pickaxe";
    public static final String ROD = "multi_rod";

    private NamespacedKey idKey;
    private final List<NamespacedKey> recipeKeys = new ArrayList<>();
    private final Map<Material, Material> smelt = new EnumMap<>(Material.class);
    private final Random random = new Random();
    private boolean applyingPiercing = false;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getConfig().options().copyDefaults(true);
        saveConfig();
        idKey = new NamespacedKey(this, "item_id");

        smelt.put(Material.RAW_IRON, Material.IRON_INGOT);
        smelt.put(Material.RAW_GOLD, Material.GOLD_INGOT);
        smelt.put(Material.RAW_COPPER, Material.COPPER_INGOT);
        smelt.put(Material.ANCIENT_DEBRIS, Material.NETHERITE_SCRAP);

        registerRecipes();
        getServer().getPluginManager().registerEvents(this, this);

        PluginCommand cmd = getCommand("tditems");
        if (cmd != null) {
            cmd.setExecutor(this);
            cmd.setTabCompleter(this);
        }
        PluginCommand recipesCmd = getCommand("customrecipes");
        if (recipesCmd != null) {
            recipesCmd.setExecutor(this);
            recipesCmd.setTabCompleter(this);
        }
        getLogger().info("ThunderdomeItems enabled.");
    }

    @Override
    public void onDisable() {
        for (NamespacedKey key : recipeKeys) {
            Bukkit.removeRecipe(key);
        }
        recipeKeys.clear();
    }

    // ------------------------------------------------------------------
    // Items
    // ------------------------------------------------------------------

    private Component line(String text, NamedTextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    public ItemStack createItem(String id) {
        ItemStack item;
        ItemMeta meta;
        if (PIERCING.equals(id)) {
            item = new ItemStack(Material.IRON_SWORD);
            meta = item.getItemMeta();
            meta.displayName(Component.text("Piercing Sword", NamedTextColor.AQUA, TextDecoration.BOLD)
                    .decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(
                    line("Iron sword stats.", NamedTextColor.GRAY),
                    line("Armored targets take exactly 2 hearts.", NamedTextColor.AQUA),
                    line("Ignores armor and enchants.", NamedTextColor.AQUA)));
        } else if (PICKAXE.equals(id)) {
            item = new ItemStack(Material.DIAMOND_PICKAXE);
            meta = item.getItemMeta();
            meta.displayName(Component.text("Advanced Pickaxe", NamedTextColor.GOLD, TextDecoration.BOLD)
                    .decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(
                    line("Diamond pickaxe stats.", NamedTextColor.GRAY),
                    line("Auto-smelts ores.", NamedTextColor.GOLD),
                    line("Bonus iron, gold and diamonds.", NamedTextColor.YELLOW)));
        } else if (ROD.equals(id)) {
            item = new ItemStack(Material.FISHING_ROD);
            meta = item.getItemMeta();
            meta.displayName(Component.text("Multi Rod", NamedTextColor.GREEN, TextDecoration.BOLD)
                    .decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(
                    line("Fishing rod stats.", NamedTextColor.GRAY),
                    line("Catches 5 fish at once.", NamedTextColor.GREEN)));
        } else {
            return null;
        }
        meta.setItemModel(new NamespacedKey("thunderdome", id));
        meta.getPersistentDataContainer().set(idKey, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }

    public boolean isItem(ItemStack stack, String id) {
