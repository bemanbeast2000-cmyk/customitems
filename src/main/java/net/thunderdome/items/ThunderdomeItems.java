package net.thunderdome.items;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.EquippableComponent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public final class ThunderdomeItems extends JavaPlugin implements Listener, TabExecutor {

    public static final String PIERCING = "piercing_sword";
    public static final String PICKAXE = "advanced_pickaxe";
    public static final String ROD = "multi_rod";
    public static final String THUNDER_AXE = "thunder_axe";
    public static final String BLOOD_BLADE = "bloodthirst_blade";
    public static final String FROST_BLADE = "frostbite_blade";
    public static final String VIPER_FANG = "viper_fang";
    public static final String THUNDER_BOW = "thunder_bow";
    public static final String BLINK_STAFF = "blink_staff";
    public static final String QUAKE_HAMMER = "quake_hammer";
    public static final String TIMBER_AXE = "timber_axe";
    public static final String GRAPPLE = "grapple_hook";
    public static final String PHOENIX = "phoenix_feather";
    public static final String WABBAJACK = "wabbajack_bow";
    public static final String DRAGON_MACE = "dragon_mace";
    private static final String STORM = "stormlord_";
    private static final String TITAN = "titan_aegis_";
    private static final String SERAPH = "seraph_";
    private static final String DRAGON = "dragonheart_";

    private record ItemDef(Material base, String name, NamedTextColor color, List<String> lore) {
    }

    private record RecipeDef(String[] shape, Map<Character, Material> ingredients) {
    }

    private static final Map<String, ItemDef> DEFS = new LinkedHashMap<>();
    private static final Map<String, RecipeDef> RECIPES = new LinkedHashMap<>();

    private static void def(String id, Material base, String name, NamedTextColor color, String... lore) {
        DEFS.put(id, new ItemDef(base, name, color, List.of(lore)));
    }

    private static void recipe(String id, String[] shape, Map<Character, Material> ingredients) {
        RECIPES.put(id, new RecipeDef(shape, ingredients));
    }

    private static final String[] PARTS = {"helmet", "chestplate", "leggings", "boots"};
    private static final String[] PART_NAMES = {"Helmet", "Chestplate", "Leggings", "Boots"};
    private static final Material[] PART_MATS = {Material.NETHERITE_HELMET, Material.NETHERITE_CHESTPLATE,
            Material.NETHERITE_LEGGINGS, Material.NETHERITE_BOOTS};

    private static void defSet(String prefix, String setName, NamedTextColor color, String... bonuses) {
        List<String> lore = new ArrayList<>();
        lore.add("Netherite armor stats.");
        lore.add(prefix.equals(DRAGON) ? "Protection VII. Unbreakable. All other enchants maxed."
                : "Protection IV, Unbreaking III, Mending. All other enchants maxed.");
        lore.add(setName + " set bonus:");
        lore.addAll(List.of(bonuses));
        for (int i = 0; i < PARTS.length; i++) {
            DEFS.put(prefix + PARTS[i], new ItemDef(PART_MATS[i], setName + " " + PART_NAMES[i], color, lore));
        }
    }

    private static void recipeSet(String prefix, Material theme) {
        String[][] shapes = {{"XYX", "X X"}, {"X X", "XYX", "XXX"}, {"XXX", "XYX", "X X"}, {"X X", "XYX"}};
        for (int i = 0; i < PARTS.length; i++) {
            RECIPES.put(prefix + PARTS[i], new RecipeDef(shapes[i],
                    Map.of('X', Material.NETHERITE_INGOT, 'Y', theme)));
        }
    }

    static {
        def(PIERCING, Material.IRON_SWORD, "Piercing Sword", NamedTextColor.AQUA,
                "Iron sword stats.", "Armored targets take exactly 2 hearts.", "Ignores armor and enchants.");
        def(PICKAXE, Material.DIAMOND_PICKAXE, "Advanced Pickaxe", NamedTextColor.GOLD,
                "Diamond pickaxe stats.", "Auto-smelts ores.", "Bonus iron, gold and diamonds.");
        def(ROD, Material.FISHING_ROD, "Multi Rod", NamedTextColor.GREEN,
                "Fishing rod stats.", "Catches 5 fish at once.");
        def(THUNDER_AXE, Material.DIAMOND_AXE, "Thunder Axe", NamedTextColor.YELLOW,
                "Diamond axe stats.", "30% chance to call down lightning.");
        def(BLOOD_BLADE, Material.DIAMOND_SWORD, "Bloodthirst Blade", NamedTextColor.DARK_RED,
                "Diamond sword stats.", "Heals you on every hit.");
        def(FROST_BLADE, Material.DIAMOND_SWORD, "Frostbite Blade", NamedTextColor.AQUA,
                "Diamond sword stats.", "Slows and freezes your target.");
        def(VIPER_FANG, Material.DIAMOND_SWORD, "Viper Fang", NamedTextColor.GREEN,
                "Diamond sword stats.", "Poisons your target.");
        def(THUNDER_BOW, Material.BOW, "Thunder Bow", NamedTextColor.BLUE,
                "Bow stats.", "Arrows call down lightning where they land.");
        def(BLINK_STAFF, Material.BLAZE_ROD, "Blink Staff", NamedTextColor.LIGHT_PURPLE,
                "Right click to teleport forward.", "Short cooldown.");
        def(QUAKE_HAMMER, Material.IRON_AXE, "Quake Hammer", NamedTextColor.GOLD,
                "Iron axe stats.", "Right click to slam the ground.", "Launches and hurts nearby enemies.");
        def(TIMBER_AXE, Material.DIAMOND_AXE, "Timber Axe", NamedTextColor.DARK_GREEN,
                "Diamond axe stats.", "Chops down a whole tree at once.");
        def(GRAPPLE, Material.FISHING_ROD, "Grappling Hook", NamedTextColor.WHITE,
                "Fishing rod stats.", "Cast it and you get pulled to the hook.");
        def(PHOENIX, Material.FEATHER, "Phoenix Feather", NamedTextColor.RED,
                "Keep it in your inventory.", "Saves you from one deadly hit.", "Consumed when it saves you.");
        def(WABBAJACK, Material.BOW, "Wabbajack Bow", NamedTextColor.DARK_PURPLE,
                "Infinity and Power V.", "Fires 75% faster.", "Every arrow inflicts a random curse.");
        defSet(STORM, "Stormlord", NamedTextColor.LIGHT_PURPLE,
                "2 pieces: Speed I", "4 pieces: Speed II, Haste II, Jump Boost",
                "4 pieces: 25% chance to strike attackers with lightning");
        defSet(TITAN, "Titan's Aegis", NamedTextColor.AQUA,
                "2 pieces: Resistance I", "4 pieces: Resistance II, +4 hearts, Fire Resistance");
        def(DRAGON_MACE, Material.MACE, "Dragon Mace", NamedTextColor.DARK_RED,
                "Wind Burst I, Density V, Mending. Unbreakable.", "Right click to dash into the air (10s cooldown).",
                "No fall damage while held.");
        defSet(DRAGON, "Dragonheart", NamedTextColor.DARK_RED,
                "2 pieces: Strength I", "4 pieces: Strength II, Resistance I, Fire Resistance",
                "4 pieces: attackers are set on fire");
        defSet(SERAPH, "Seraph", NamedTextColor.WHITE,
                "2 pieces: Regeneration I", "4 pieces: Regeneration II, Slow Falling, Night Vision");
        recipe(PIERCING, new String[] {"PDP", "PDP", "S S"},
                Map.of('P', Material.PRISMARINE_SHARD, 'D', Material.DIAMOND, 'S', Material.STICK));
        recipe(PICKAXE, new String[] {"IDI", "ISD", " S "},
                Map.of('I', Material.IRON_INGOT, 'D', Material.DIAMOND, 'S', Material.STICK));
        recipe(ROD, new String[] {"  D", " DT", "S T"},
                Map.of('D', Material.DIAMOND, 'T', Material.STRING, 'S', Material.STICK));
        recipe(THUNDER_AXE, new String[] {"DD ", "DL ", " S "},
                Map.of('D', Material.DIAMOND, 'L', Material.LIGHTNING_ROD, 'S', Material.STICK));
        recipe(BLOOD_BLADE, new String[] {" D ", "RDR", " S "},
                Map.of('D', Material.DIAMOND, 'R', Material.REDSTONE_BLOCK, 'S', Material.STICK));
        recipe(FROST_BLADE, new String[] {" B ", " D ", " S "},
                Map.of('B', Material.BLUE_ICE, 'D', Material.DIAMOND, 'S', Material.STICK));
        recipe(VIPER_FANG, new String[] {" E ", " D ", " S "},
                Map.of('E', Material.SPIDER_EYE, 'D', Material.DIAMOND, 'S', Material.STICK));
        recipe(THUNDER_BOW, new String[] {" DT", "L T", " DT"},
                Map.of('D', Material.DIAMOND, 'T', Material.STRING, 'L', Material.LIGHTNING_ROD));
        recipe(BLINK_STAFF, new String[] {" ED", " SE", "S  "},
                Map.of('E', Material.ENDER_PEARL, 'D', Material.DIAMOND, 'S', Material.STICK));
        recipe(QUAKE_HAMMER, new String[] {"BDB", "BDB", " S "},
                Map.of('B', Material.IRON_BLOCK, 'D', Material.DIAMOND, 'S', Material.STICK));
        recipe(TIMBER_AXE, new String[] {"DE ", "DS ", " S "},
                Map.of('D', Material.DIAMOND, 'E', Material.EMERALD, 'S', Material.STICK));
        recipe(GRAPPLE, new String[] {"  H", " IT", "I T"},
                Map.of('H', Material.TRIPWIRE_HOOK, 'I', Material.IRON_INGOT, 'T', Material.STRING));
        recipe(PHOENIX, new String[] {"FGF", "GTG", "FGF"},
                Map.of('F', Material.FEATHER, 'G', Material.GOLD_INGOT, 'T', Material.GHAST_TEAR));
        recipe(WABBAJACK, new String[] {" DT", "BXT", " DT"},
                Map.of('D', Material.DIAMOND, 'T', Material.STRING, 'B', Material.BOW,
                        'X', Material.DRAGON_BREATH));
        recipeSet(STORM, Material.LIGHTNING_ROD);
        recipeSet(TITAN, Material.TOTEM_OF_UNDYING);
        recipeSet(SERAPH, Material.NETHER_STAR);
        recipeSet(DRAGON, Material.DRAGON_BREATH);
        recipe(DRAGON_MACE, new String[] {"E"}, Map.of('E', Material.DRAGON_EGG));
    }

    private NamespacedKey idKey;
    private NamespacedKey boltKey;
    private NamespacedKey equippedKey;
    private final Set<UUID> nightVisionUsers = new HashSet<>();
    private final Set<UUID> healthBoostUsers = new HashSet<>();
    private final Map<UUID, String> fullSet = new HashMap<>();
    private final Map<UUID, ItemDisplay> displays = new HashMap<>();
    private final List<NamespacedKey> recipeKeys = new ArrayList<>();
    private final Map<Material, Material> smelt = new EnumMap<>(Material.class);
    private final Map<String, Long> cooldowns = new HashMap<>();
    private final Random random = new Random();
    private boolean applyingPiercing = false;
    private boolean inAbility = false;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getConfig().options().copyDefaults(true);
        saveConfig();
        idKey = new NamespacedKey(this, "item_id");
        boltKey = new NamespacedKey(this, "thunder_arrow");
        equippedKey = new NamespacedKey(this, "equipped_backpack");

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
        PluginCommand backpackCmd = getCommand("wearbag");
        if (backpackCmd != null) {
            backpackCmd.setExecutor(this);
            backpackCmd.setTabCompleter(this);
        }
        Bukkit.getScheduler().runTaskTimer(this, this::tickBackpacks, 1L, 1L);
        Bukkit.getScheduler().runTaskTimer(this, this::tickPassives, 20L, 20L);
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (getEquipped(online) != null) {
                spawnBackpackDisplay(online);
            }
        }
        getLogger().info("ThunderdomeItems enabled with " + DEFS.size() + " custom items.");
    }

    @Override
    public void onDisable() {
        for (Player online : Bukkit.getOnlinePlayers()) {
        }
        for (ItemDisplay d : displays.values()) {
            d.remove();
        }
        displays.clear();
        for (NamespacedKey key : recipeKeys) {
            Bukkit.removeRecipe(key);
        }
        recipeKeys.clear();
    }

    // ------------------------------------------------------------------
    // Items
    // ------------------------------------------------------------------

    /** Gives every Advanced Pickaxe in this inventory Efficiency V, Unbreaking III and Mending. */
    private void upgradePickaxes(Inventory inv) {
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!isItem(stack, PICKAXE)) {
                continue;
            }
            ItemMeta meta = stack.getItemMeta();
            boolean changed = false;
            if (meta.getEnchantLevel(Enchantment.EFFICIENCY) < 5) {
                meta.addEnchant(Enchantment.EFFICIENCY, 5, true);
                changed = true;
            }
            if (meta.getEnchantLevel(Enchantment.UNBREAKING) < 3) {
                meta.addEnchant(Enchantment.UNBREAKING, 3, true);
                changed = true;
            }
            if (meta.getEnchantLevel(Enchantment.MENDING) < 1) {
                meta.addEnchant(Enchantment.MENDING, 1, true);
                changed = true;
            }
            if (changed) {
                stack.setItemMeta(meta);
                inv.setItem(i, stack);
            }
        }
    }

    private Component line(String text, NamedTextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    public ItemStack createItem(String id) {
        ItemDef def = DEFS.get(id);
        if (def == null) {
            return null;
        }
        ItemStack item = new ItemStack(def.base());
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(def.name(), def.color(), TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));
        List<Component> lore = new ArrayList<>();
        for (int i = 0; i < def.lore().size(); i++) {
            lore.add(line(def.lore().get(i), i == 0 ? NamedTextColor.GRAY : def.color()));
        }
        meta.lore(lore);
        meta.setItemModel(new NamespacedKey("thunderdome", id));
        if (id.startsWith(STORM) || id.startsWith(TITAN) || id.startsWith(SERAPH) || id.startsWith(DRAGON)) {
            if (id.startsWith(DRAGON)) {
                meta.addEnchant(Enchantment.PROTECTION, 7, true);
                meta.setUnbreakable(true);
            } else {
                meta.addEnchant(Enchantment.PROTECTION, 4, true);
                meta.addEnchant(Enchantment.UNBREAKING, 3, true);
                meta.addEnchant(Enchantment.MENDING, 1, true);
            }
            // Every other armor enchant at max level for this slot
            if (id.endsWith("helmet")) {
                meta.addEnchant(Enchantment.RESPIRATION, 3, true);
                meta.addEnchant(Enchantment.AQUA_AFFINITY, 1, true);
            } else if (id.endsWith("leggings")) {
                meta.addEnchant(Enchantment.SWIFT_SNEAK, 3, true);
            } else if (id.endsWith("boots")) {
                meta.addEnchant(Enchantment.FEATHER_FALLING, 4, true);
                meta.addEnchant(Enchantment.DEPTH_STRIDER, 3, true);
                meta.addEnchant(Enchantment.SOUL_SPEED, 3, true);
            }
            // Custom worn look from the resource pack (assets/thunderdome/equipment/<set>.json)
            String setModel = id.startsWith(STORM) ? "stormlord" : id.startsWith(TITAN) ? "titan_aegis"
                    : id.startsWith(DRAGON) ? "dragonheart" : "seraph";
            EquipmentSlot armorSlot = id.endsWith("helmet") ? EquipmentSlot.HEAD
                    : id.endsWith("chestplate") ? EquipmentSlot.CHEST
                    : id.endsWith("leggings") ? EquipmentSlot.LEGS : EquipmentSlot.FEET;
            EquippableComponent worn = meta.getEquippable();
            worn.setSlot(armorSlot);
            worn.setModel(new NamespacedKey("thunderdome", setModel));
            // No equip sound (silent when putting on / taking off)
            org.bukkit.Sound silent = org.bukkit.Registry.SOUNDS.get(NamespacedKey.minecraft("intentionally_empty"));
            if (silent != null) worn.setEquipSound(silent);
            meta.setEquippable(worn);
        }
        if (id.equals(PICKAXE)) {
            meta.addEnchant(Enchantment.EFFICIENCY, 5, true);
            meta.addEnchant(Enchantment.UNBREAKING, 3, true);
            meta.addEnchant(Enchantment.MENDING, 1, true);
        }
        if (id.equals(DRAGON_MACE)) {
            meta.addEnchant(Enchantment.WIND_BURST, 1, true);
            meta.addEnchant(Enchantment.DENSITY, 5, true);
            meta.addEnchant(Enchantment.MENDING, 1, true);
            meta.setUnbreakable(true);
        }
        if (id.equals(WABBAJACK)) {
            meta.addEnchant(Enchantment.INFINITY, 1, true);
            meta.addEnchant(Enchantment.POWER, 5, true);
        }
        meta.getPersistentDataContainer().set(idKey, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }

    /** Returns the custom item id of this stack, or null if it is not one of ours. */
    public String itemId(ItemStack stack) {
        if (stack == null || stack.getType().isAir() || !stack.hasItemMeta()) {
            return null;
        }
        return stack.getItemMeta().getPersistentDataContainer().get(idKey, PersistentDataType.STRING);
    }

    public boolean isItem(ItemStack stack, String id) {
        return id.equals(itemId(stack));
    }

    private boolean onCooldown(Player player, String key, long millis) {
        String k = player.getUniqueId() + key;
        long now = System.currentTimeMillis();
        Long until = cooldowns.get(k);
        if (until != null && until > now) {
            long left = (until - now + 999) / 1000;
            player.sendActionBar(Component.text("Cooldown: " + left + "s", NamedTextColor.RED));
            return true;
        }
        cooldowns.put(k, now + millis);
        return false;
    }

    // ------------------------------------------------------------------
    // Recipes
    // ------------------------------------------------------------------

    private void registerRecipes() {
        for (Map.Entry<String, RecipeDef> entry : RECIPES.entrySet()) {
            String id = entry.getKey();
            RecipeDef rd = entry.getValue();
            NamespacedKey key = new NamespacedKey(this, id);
            Bukkit.removeRecipe(key);
            ShapedRecipe recipe = new ShapedRecipe(key, createItem(id));
            recipe.shape(rd.shape());
            for (Map.Entry<Character, Material> ing : rd.ingredients().entrySet()) {
                recipe.setIngredient(ing.getKey(), ing.getValue());
            }
            Bukkit.addRecipe(recipe);
            recipeKeys.add(key);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        event.getPlayer().discoverRecipes(recipeKeys);
        upgradePickaxes(event.getPlayer().getInventory());
        upgradePickaxes(event.getPlayer().getEnderChest());
    }

    // ------------------------------------------------------------------
    // Piercing Sword: fixed damage to armored targets
    // ------------------------------------------------------------------

    private boolean hasArmor(LivingEntity target) {
        EntityEquipment eq = target.getEquipment();
        if (eq == null) {
            return false;
        }
        for (ItemStack piece : eq.getArmorContents()) {
            if (piece != null && !piece.getType().isAir()) {
                return true;
            }
        }
        return false;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPiercingHit(EntityDamageByEntityEvent event) {
        if (applyingPiercing || inAbility) {
            return;
        }
        if (!(event.getDamager() instanceof Player player)) {
            return;
        }
        if (!(event.getEntity() instanceof LivingEntity target)) {
            return;
        }
        DamageCause cause = event.getCause();
        if (cause != DamageCause.ENTITY_ATTACK && cause != DamageCause.ENTITY_SWEEP_ATTACK) {
            return;
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (!isItem(hand, PIERCING)) {
            return;
        }
        // Unarmored targets just take normal iron-sword damage.
        if (!hasArmor(target)) {
            return;
        }

        // Armored targets take a fixed amount (default 4.0 = 2 hearts), scaled by the attack charge.
        double fixed = getConfig().getDouble("piercing-sword.armored-damage", 4.0);
        double charge = cause == DamageCause.ENTITY_ATTACK ? player.getAttackCooldown() : 1.0;
        double damage = fixed * (0.2 + charge * charge * 0.8);
        event.setCancelled(true);

        double before = target.getHealth();
        DamageSource source = DamageSource.builder(DamageType.MAGIC)
                .withCausingEntity(player)
                .withDirectEntity(player)
                .build();

        applyingPiercing = true;
        try {
            if (before <= damage) {
                // Lethal: let the game handle the kill (totems, kill credit, drops).
                target.damage(1000.0, source);
            } else {
                // Tiny hit for the hurt animation/knockback/credit, then set the exact result.
                target.damage(0.01, source);
                boolean landed = target.getHealth() < before && !target.isDead();
                boolean immune = target instanceof Player tp
                        && (tp.getGameMode() == GameMode.CREATIVE || tp.getGameMode() == GameMode.SPECTATOR);
                if (landed && !immune) {
                    target.setHealth(Math.max(0.5, before - damage));
                }
            }
        } finally {
            applyingPiercing = false;
        }

        int fire = hand.getEnchantmentLevel(Enchantment.FIRE_ASPECT);
        if (fire > 0) {
            target.setFireTicks(Math.max(target.getFireTicks(), fire * 80));
        }

        if (getConfig().getBoolean("piercing-sword.manual-knockback", true)
                && cause == DamageCause.ENTITY_ATTACK) {
            int kb = hand.getEnchantmentLevel(Enchantment.KNOCKBACK);
            double strength = 0.4 + kb * 0.5;
            Vector push = target.getLocation().toVector().subtract(player.getLocation().toVector());
            push.setY(0);
            if (push.lengthSquared() > 0.0001) {
                push.normalize().multiply(strength);
                push.setY(0.2);
                target.setVelocity(target.getVelocity().add(push));
            }
        }

        if (cause == DamageCause.ENTITY_ATTACK) {
            damageMainHand(player, hand);
        }
    }

    private void damageMainHand(Player player, ItemStack hand) {
        ItemMeta meta = hand.getItemMeta();
        if (!(meta instanceof Damageable damageable) || meta.isUnbreakable()) {
            return;
        }
        int unbreaking = hand.getEnchantmentLevel(Enchantment.UNBREAKING);
        if (unbreaking > 0 && random.nextInt(unbreaking + 1) != 0) {
            return;
        }
        damageable.setDamage(damageable.getDamage() + 1);
        if (damageable.getDamage() >= hand.getType().getMaxDurability()) {
            player.getInventory().setItemInMainHand(null);
        } else {
            hand.setItemMeta(damageable);
            player.getInventory().setItemInMainHand(hand);
        }
    }

    // ------------------------------------------------------------------
    // Melee abilities: Thunder Axe, Bloodthirst, Frostbite, Viper Fang
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMeleeAbility(EntityDamageByEntityEvent event) {
        if (applyingPiercing || inAbility) {
            return;
        }
        if (event.getCause() != DamageCause.ENTITY_ATTACK) {
            return;
        }
        if (!(event.getDamager() instanceof Player player)) {
            return;
        }
        if (!(event.getEntity() instanceof LivingEntity target)) {
            return;
        }
        String id = itemId(player.getInventory().getItemInMainHand());
        if (id == null) {
            return;
        }
        World world = target.getWorld();
        Location loc = target.getLocation();
        switch (id) {
            case THUNDER_AXE -> {
                if (random.nextDouble() < getConfig().getDouble("thunder-axe.chance", 0.30)) {
                    world.strikeLightningEffect(loc);
                    target.setNoDamageTicks(0);
                    inAbility = true;
                    try {
                        target.damage(getConfig().getDouble("thunder-axe.damage", 6.0), player);
                    } finally {
                        inAbility = false;
                    }
                    target.setFireTicks(60);
                }
            }
            case BLOOD_BLADE -> {
                double heal = Math.min(getConfig().getDouble("bloodthirst-blade.max-heal", 4.0),
                        event.getFinalDamage() * getConfig().getDouble("bloodthirst-blade.lifesteal", 0.35));
                AttributeInstance max = player.getAttribute(Attribute.MAX_HEALTH);
                double cap = max != null ? max.getValue() : 20.0;
                if (heal > 0) {
                    player.setHealth(Math.min(cap, player.getHealth() + heal));
                    world.spawnParticle(Particle.HEART, player.getLocation().add(0, 1.8, 0), 3, 0.3, 0.2, 0.3, 0);
                }
            }
            case FROST_BLADE -> {
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,
                        getConfig().getInt("frostbite-blade.slow-ticks", 60), 1));
                target.setFreezeTicks(Math.max(target.getFreezeTicks(), 140));
                world.spawnParticle(Particle.SNOWFLAKE, loc.add(0, 1, 0), 20, 0.3, 0.5, 0.3, 0.02);
            }
            case VIPER_FANG -> {
                target.addPotionEffect(new PotionEffect(PotionEffectType.POISON,
                        getConfig().getInt("viper-fang.poison-ticks", 100), 1));
            }
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------
    // Right-click abilities: Blink Staff, Quake Hammer
    // ------------------------------------------------------------------

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !event.getAction().isRightClick()) {
            return;
        }
        Player player = event.getPlayer();
        String id = itemId(player.getInventory().getItemInMainHand());
        if (id == null) {
            return;
        }
        if (id.equals(BLINK_STAFF)) {
            event.setCancelled(true);
            blink(player);
        } else if (id.equals(QUAKE_HAMMER)) {
            event.setCancelled(true);
            quake(player);
        } else if (id.equals(DRAGON_MACE)) {
            Block clicked = event.getClickedBlock();
            if (clicked == null || !clicked.getType().isInteractable()) {
                dragonDash(player);
            }
        }
    }

    private void blink(Player player) {
        if (onCooldown(player, BLINK_STAFF, getConfig().getLong("blink-staff.cooldown-ms", 2000L))) {
            return;
        }
        double range = getConfig().getDouble("blink-staff.range", 10.0);
        Location eye = player.getEyeLocation();
        Vector dir = eye.getDirection().normalize();
        Location best = null;
        for (double d = 1.0; d <= range; d += 0.5) {
            Location p = eye.clone().add(dir.clone().multiply(d));
            if (!p.getBlock().isPassable() || !p.clone().subtract(0, 1, 0).getBlock().isPassable()) {
                break;
            }
            best = new Location(p.getWorld(), p.getX(), p.getY() - 1.0, p.getZ(), eye.getYaw(), eye.getPitch());
        }
        if (best == null) {
            player.sendActionBar(Component.text("No room to blink.", NamedTextColor.RED));
            return;
        }
        World world = player.getWorld();
        world.spawnParticle(Particle.PORTAL, player.getLocation().add(0, 1, 0), 40, 0.3, 0.6, 0.3, 0.5);
        world.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);
        player.teleport(best);
        player.setFallDistance(0);
        world.spawnParticle(Particle.PORTAL, best.clone().add(0, 1, 0), 40, 0.3, 0.6, 0.3, 0.5);
        world.playSound(best, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.2f);
    }

    private void quake(Player player) {
        if (onCooldown(player, QUAKE_HAMMER, getConfig().getLong("quake-hammer.cooldown-ms", 8000L))) {
            return;
        }
        double radius = getConfig().getDouble("quake-hammer.radius", 5.0);
        double damage = getConfig().getDouble("quake-hammer.damage", 6.0);
        Location center = player.getLocation();
        World world = player.getWorld();
        for (Entity e : player.getNearbyEntities(radius, radius, radius)) {
            if (!(e instanceof LivingEntity victim) || e == player) {
                continue;
            }
            Vector push = victim.getLocation().toVector().subtract(center.toVector());
            push.setY(0);
            if (push.lengthSquared() > 0.0001) {
                push.normalize().multiply(1.2);
            }
            push.setY(0.8);
            victim.setVelocity(push);
            victim.setNoDamageTicks(0);
            inAbility = true;
            try {
                victim.damage(damage, player);
            } finally {
                inAbility = false;
            }
        }
        world.spawnParticle(Particle.CLOUD, center.clone().add(0, 0.2, 0), 60, radius / 3, 0.1, radius / 3, 0.05);
        world.spawnParticle(Particle.CRIT, center.clone().add(0, 0.5, 0), 40, radius / 3, 0.3, radius / 3, 0.2);
        world.playSound(center, Sound.ENTITY_GENERIC_EXPLODE, 1.0f, 0.8f);
    }

    // ------------------------------------------------------------------
    // Thunder Bow: arrows call down lightning
    // ------------------------------------------------------------------

    @EventHandler(ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        if (!isItem(event.getBow(), THUNDER_BOW)) {
            return;
        }
        event.getProjectile().getPersistentDataContainer().set(boltKey, PersistentDataType.BYTE, (byte) 1);
    }

    // ------------------------------------------------------------------
    // God armor sets: Stormlord, Titan's Aegis, Seraph
    //   2 pieces = small bonus, 4 pieces = full set bonus
    // ------------------------------------------------------------------

    private int countSet(Player p, String prefix) {
        int n = 0;
        for (ItemStack piece : p.getInventory().getArmorContents()) {
            String id = itemId(piece);
            if (id != null && id.startsWith(prefix)) {
                n++;
            }
        }
        return n;
    }

    private void buff(Player p, PotionEffectType type, int amp, int ticks) {
        p.addPotionEffect(new PotionEffect(type, ticks, amp, true, false, false));
    }

    private void tickPassives() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            UUID id = p.getUniqueId();
            int storm = countSet(p, STORM);
            int titan = countSet(p, TITAN);
            int seraph = countSet(p, SERAPH);
            int dragon = countSet(p, DRAGON);

            if (storm >= 2) {
                buff(p, PotionEffectType.SPEED, storm == 4 ? 1 : 0, 60);
            }
            if (storm == 4) {
                buff(p, PotionEffectType.HASTE, 1, 60);
                buff(p, PotionEffectType.JUMP_BOOST, 0, 60);
            }
            if (titan >= 2) {
                buff(p, PotionEffectType.RESISTANCE, titan == 4 ? 1 : 0, 60);
            }
            if (titan == 4) {
                buff(p, PotionEffectType.FIRE_RESISTANCE, 0, 60);
                buff(p, PotionEffectType.HEALTH_BOOST, getConfig().getInt("titan-set.health-boost-level", 1), 60);
                healthBoostUsers.add(id);
            } else if (healthBoostUsers.remove(id)) {
                p.removePotionEffect(PotionEffectType.HEALTH_BOOST);
            }
            if (dragon >= 2) {
                buff(p, PotionEffectType.STRENGTH, dragon == 4 ? 1 : 0, 60);
            }
            if (dragon == 4) {
                buff(p, PotionEffectType.RESISTANCE, 0, 60);
                buff(p, PotionEffectType.FIRE_RESISTANCE, 0, 60);
            }
            if (seraph >= 2) {
                buff(p, PotionEffectType.REGENERATION, seraph == 4 ? 1 : 0, 60);
            }
            if (seraph == 4) {
                buff(p, PotionEffectType.SLOW_FALLING, 0, 60);
                buff(p, PotionEffectType.NIGHT_VISION, 0, 260);
                nightVisionUsers.add(id);
            } else if (nightVisionUsers.remove(id)) {
                p.removePotionEffect(PotionEffectType.NIGHT_VISION);
            }

            String full = storm == 4 ? "Stormlord" : titan == 4 ? "Titan's Aegis" : dragon == 4 ? "Dragonheart"
                    : seraph == 4 ? "Seraph" : null;
            String before = fullSet.get(id);
            if (full != null && !full.equals(before)) {
                fullSet.put(id, full);
                p.sendActionBar(Component.text(full + " set bonus active!", NamedTextColor.GOLD));
                p.getWorld().playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.2f);
            } else if (full == null && before != null) {
                fullSet.remove(id);
            }
        }
    }

    private void dragonDash(Player player) {
        if (onCooldown(player, DRAGON_MACE, getConfig().getLong("dragon-mace.cooldown-ms", 10000L))) {
            return;
        }
        double power = getConfig().getDouble("dragon-mace.dash-power", 1.0);
        Vector dir = player.getEyeLocation().getDirection();
        Vector boost = new Vector(dir.getX() * power, 1.0 * power + Math.max(0.0, dir.getY()) * 0.6, dir.getZ() * power);
        player.setVelocity(boost);
        World world = player.getWorld();
        world.spawnParticle(Particle.CLOUD, player.getLocation(), 25, 0.3, 0.1, 0.3, 0.1);
        world.playSound(player.getLocation(), Sound.ENTITY_WIND_CHARGE_WIND_BURST, 1.0f, 1.0f);
    }

    @EventHandler(ignoreCancelled = true)
    public void onMaceFall(EntityDamageEvent event) {
        if (event.getCause() == DamageCause.FALL && event.getEntity() instanceof Player player
                && heldWithId(player, DRAGON_MACE) != null) {
            event.setCancelled(true);
        }
    }

    /** Dragonheart full set: melee attackers are set on fire. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDragonheartHit(EntityDamageByEntityEvent event) {
        if (event.getCause() != DamageCause.ENTITY_ATTACK || !(event.getEntity() instanceof Player victim)
                || countSet(victim, DRAGON) < 4) {
            return;
        }
        if (event.getDamager() instanceof LivingEntity attacker && attacker != victim) {
            attacker.setFireTicks(Math.max(attacker.getFireTicks(), 100));
        }
    }

    /** Stormlord full set: 25% chance to strike a melee attacker with lightning. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onStormlordHit(EntityDamageByEntityEvent event) {
        if (inAbility || applyingPiercing || event.getCause() != DamageCause.ENTITY_ATTACK) {
            return;
        }
        if (!(event.getEntity() instanceof Player victim) || countSet(victim, STORM) < 4) {
            return;
        }
        if (!(event.getDamager() instanceof LivingEntity attacker) || attacker == victim) {
            return;
        }
        if (random.nextDouble() >= getConfig().getDouble("stormlord-set.chance", 0.25)) {
            return;
        }
        String key = victim.getUniqueId() + "storm";
        long now = System.currentTimeMillis();
        Long until = cooldowns.get(key);
        if (until != null && until > now) {
            return;
        }
        cooldowns.put(key, now + 3000L);
        attacker.getWorld().strikeLightningEffect(attacker.getLocation());
        attacker.setNoDamageTicks(0);
        inAbility = true;
        try {
            attacker.damage(getConfig().getDouble("stormlord-set.damage", 6.0), victim);
        } finally {
            inAbility = false;
        }
    }

    private static final List<String> CURSES = List.of("slowness", "weakness", "poison", "wither", "blindness",
            "nausea", "hunger", "mining_fatigue", "levitation", "darkness");

    private PotionEffect randomCurse() {
        return switch (CURSES.get(random.nextInt(CURSES.size()))) {
            case "slowness" -> new PotionEffect(PotionEffectType.SLOWNESS, 200, 2);
            case "weakness" -> new PotionEffect(PotionEffectType.WEAKNESS, 300, 1);
            case "poison" -> new PotionEffect(PotionEffectType.POISON, 120, 1);
            case "wither" -> new PotionEffect(PotionEffectType.WITHER, 100, 1);
            case "blindness" -> new PotionEffect(PotionEffectType.BLINDNESS, 100, 0);
            case "nausea" -> new PotionEffect(PotionEffectType.NAUSEA, 200, 0);
            case "hunger" -> new PotionEffect(PotionEffectType.HUNGER, 300, 2);
            case "mining_fatigue" -> new PotionEffect(PotionEffectType.MINING_FATIGUE, 300, 2);
            case "levitation" -> new PotionEffect(PotionEffectType.LEVITATION, 80, 0);
            default -> new PotionEffect(PotionEffectType.DARKNESS, 200, 0);
        };
    }

    /** Wabbajack Bow: a short pull gives a full-power shot (75% faster) and the arrow carries a random curse. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onWabbajackShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player) || !isItem(event.getBow(), WABBAJACK)) {
            return;
        }
        double force = event.getForce();
        double speed = getConfig().getDouble("wabbajack-bow.speed-multiplier", 1.75);
        double pull = -1.0 + Math.sqrt(1.0 + 3.0 * force);
        double boosted = Math.min(1.0, pull * speed);
        double boostedForce = Math.min(1.0, (boosted * boosted + 2.0 * boosted) / 3.0);
        Entity proj = event.getProjectile();
        if (force > 0.0001) {
            proj.setVelocity(proj.getVelocity().multiply(boostedForce / force));
        }
        if (proj instanceof AbstractArrow arrow && boostedForce >= 1.0) {
            arrow.setCritical(true);
        }
        if (proj instanceof Arrow arrow) {
            PotionEffect curse = randomCurse();
            arrow.addCustomEffect(curse, true);
            player.sendActionBar(Component.text("Wabbajack: " + curse.getType().getKey().getKey().replace('_', ' '),
                    NamedTextColor.DARK_PURPLE));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onArrowHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof AbstractArrow arrow)) {
            return;
        }
        if (!arrow.getPersistentDataContainer().has(boltKey, PersistentDataType.BYTE)) {
            return;
        }
        Location loc = event.getHitEntity() != null ? event.getHitEntity().getLocation() : arrow.getLocation();
        arrow.getPersistentDataContainer().remove(boltKey);
        arrow.remove();
        loc.getWorld().strikeLightning(loc);
    }

    // ------------------------------------------------------------------
    // Timber Axe: chops the whole tree
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTimber(BlockBreakEvent event) {
        if (inAbility) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (!isItem(tool, TIMBER_AXE) || player.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        Block origin = event.getBlock();
        if (!Tag.LOGS.isTagged(origin.getType()) || player.isSneaking()) {
            return;
        }
        int limit = getConfig().getInt("timber-axe.max-logs", 64);
        Set<Block> seen = new HashSet<>();
        Deque<Block> queue = new ArrayDeque<>();
        List<Block> logs = new ArrayList<>();
        seen.add(origin);
        queue.add(origin);
        while (!queue.isEmpty() && logs.size() < limit) {
            Block current = queue.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) {
                            continue;
                        }
                        Block next = current.getRelative(dx, dy, dz);
                        if (seen.contains(next) || !Tag.LOGS.isTagged(next.getType())) {
                            continue;
                        }
                        seen.add(next);
                        queue.add(next);
                        logs.add(next);
                        if (logs.size() >= limit) {
                            break;
                        }
                    }
                }
            }
        }
        int broken = 0;
        inAbility = true;
        try {
            for (Block log : logs) {
                BlockBreakEvent test = new BlockBreakEvent(log, player);
                Bukkit.getPluginManager().callEvent(test);
                if (test.isCancelled()) {
                    continue;
                }
                log.breakNaturally(tool);
                broken++;
            }
        } finally {
            inAbility = false;
        }
        for (int i = 0; i < broken / 2; i++) {
            ItemStack hand = player.getInventory().getItemInMainHand();
            if (!isItem(hand, TIMBER_AXE)) {
                break;
            }
            damageMainHand(player, hand);
        }
    }

    // ------------------------------------------------------------------
    // Grappling Hook and Multi Rod (fishing)
    // ------------------------------------------------------------------

    private ItemStack heldWithId(Player player, String id) {
        ItemStack main = player.getInventory().getItemInMainHand();
        if (isItem(main, id)) {
            return main;
        }
        ItemStack off = player.getInventory().getItemInOffHand();
        if (isItem(off, id)) {
            return off;
        }
        return null;
    }

    @EventHandler(ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        Player player = event.getPlayer();
        PlayerFishEvent.State state = event.getState();

        if (state == PlayerFishEvent.State.IN_GROUND) {
            if (heldWithId(player, GRAPPLE) == null) {
                return;
            }
            if (onCooldown(player, GRAPPLE, getConfig().getLong("grappling-hook.cooldown-ms", 1500L))) {
                return;
            }
            FishHook hook = event.getHook();
            Vector pull = hook.getLocation().toVector().subtract(player.getLocation().toVector());
            double length = pull.length();
            if (length < 2.0) {
                return;
            }
            double speed = Math.min(getConfig().getDouble("grappling-hook.max-speed", 2.8), 0.8 + length * 0.1);
            pull.normalize().multiply(speed);
            pull.setY(pull.getY() + 0.3);
            player.setVelocity(pull);
            player.setFallDistance(0);
            player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.6f, 1.6f);
            return;
        }

        if (state != PlayerFishEvent.State.CAUGHT_FISH) {
            return;
        }
        if (heldWithId(player, ROD) == null) {
            return;
        }
        Entity caught = event.getCaught();
        if (!(caught instanceof Item caughtItem)) {
            return;
        }
        Material type = caughtItem.getItemStack().getType();
        if (type != Material.COD && type != Material.SALMON
                && type != Material.PUFFERFISH && type != Material.TROPICAL_FISH) {
            return; // treasure and junk stay single
        }
        int total = Math.max(1, getConfig().getInt("multi-rod.fish-per-catch", 5));
        Location from = caughtItem.getLocation();
        for (int i = 1; i < total; i++) {
            Item extra = from.getWorld().dropItem(from, new ItemStack(randomFish()));
            extra.setVelocity(caughtItem.getVelocity());
        }
    }

    private Material randomFish() {
        int roll = random.nextInt(100);
        if (roll < 60) {
            return Material.COD;
        } else if (roll < 85) {
            return Material.SALMON;
        } else if (roll < 98) {
            return Material.PUFFERFISH;
        }
        return Material.TROPICAL_FISH;
    }

    // ------------------------------------------------------------------
    // Phoenix Feather: saves you from a deadly hit
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeadlyHit(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (event.getFinalDamage() < player.getHealth()) {
            return;
        }
        Inventory inv = player.getInventory();
        int slot = -1;
        for (int i = 0; i < inv.getSize(); i++) {
            if (isItem(inv.getItem(i), PHOENIX)) {
                slot = i;
                break;
            }
        }
        if (slot < 0) {
            return;
        }
        ItemStack feather = inv.getItem(slot);
        if (feather.getAmount() > 1) {
            feather.setAmount(feather.getAmount() - 1);
        } else {
            inv.setItem(slot, null);
        }
        event.setCancelled(true);

        AttributeInstance max = player.getAttribute(Attribute.MAX_HEALTH);
        double cap = max != null ? max.getValue() : 20.0;
        player.setHealth(Math.max(2.0, cap * 0.6));
        player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 200, 1));
        player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 200, 1));
        player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 200, 0));
        player.setFireTicks(0);
        World world = player.getWorld();
        Location loc = player.getLocation().add(0, 1, 0);
        world.spawnParticle(Particle.TOTEM_OF_UNDYING, loc, 80, 0.5, 0.8, 0.5, 0.4);
        world.spawnParticle(Particle.FLAME, loc, 60, 0.6, 0.8, 0.6, 0.1);
        world.playSound(loc, Sound.ITEM_TOTEM_USE, 1.0f, 1.0f);
        for (Entity e : player.getNearbyEntities(4, 4, 4)) {
            if (e instanceof LivingEntity near && e != player) {
                near.setFireTicks(100);
            }
        }
        player.sendMessage(Component.text("Your Phoenix Feather saved you!", NamedTextColor.RED));
    }

    // ------------------------------------------------------------------
    // Advanced Pickaxe: auto-smelt + bonus drops
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onOreDrops(BlockDropItemEvent event) {
        Player player = event.getPlayer();
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (!isItem(tool, PICKAXE)) {
            return;
        }

        // Auto-smelt every drop that has a smelted form.
        for (Item drop : event.getItems()) {
            ItemStack stack = drop.getItemStack();
            Material result = smelt.get(stack.getType());
            if (result != null) {
                stack.setType(result);
                drop.setItemStack(stack);
            }
        }

        // Nether ores get a Fortune effect (even Ancient Debris), plus a chance at a netherite block.
        Material mined = event.getBlockState().getType();
        if ((mined == Material.NETHER_QUARTZ_ORE || mined == Material.NETHER_GOLD_ORE || mined == Material.ANCIENT_DEBRIS)
                && tool.getEnchantmentLevel(Enchantment.SILK_TOUCH) == 0) {
            int fortune = getConfig().getInt("advanced-pickaxe.nether-fortune", 3);
            int mult = Math.max(0, random.nextInt(fortune + 2) - 1) + 1;
            if (mult > 1) {
                for (Item drop : event.getItems()) {
                    ItemStack stack = drop.getItemStack();
                    stack.setAmount(Math.min(64, stack.getAmount() * mult));
                    drop.setItemStack(stack);
                }
            }
            if (mined == Material.ANCIENT_DEBRIS
                    && random.nextDouble() < getConfig().getDouble("advanced-pickaxe.netherite-block-chance", 0.20)) {
                Location at = event.getBlockState().getLocation().add(0.5, 0.5, 0.5);
                at.getWorld().dropItemNaturally(at, new ItemStack(Material.NETHERITE_BLOCK));
                player.sendActionBar(Component.text("Lucky! A netherite block!", NamedTextColor.GOLD));
                at.getWorld().playSound(at, Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
            }
        }

        // Bonus drops: each ore can also randomly drop extra iron, gold and diamonds.
        if (tool.getEnchantmentLevel(Enchantment.SILK_TOUCH) > 0) {
            return;
        }
        String oreKey = switch (event.getBlockState().getType()) {
            case IRON_ORE, DEEPSLATE_IRON_ORE -> "iron_ore";
            case GOLD_ORE, DEEPSLATE_GOLD_ORE -> "gold_ore";
            case DIAMOND_ORE, DEEPSLATE_DIAMOND_ORE -> "diamond_ore";
            case COAL_ORE, DEEPSLATE_COAL_ORE, COPPER_ORE, DEEPSLATE_COPPER_ORE,
                 LAPIS_ORE, DEEPSLATE_LAPIS_ORE, REDSTONE_ORE, DEEPSLATE_REDSTONE_ORE,
                 EMERALD_ORE, DEEPSLATE_EMERALD_ORE,
                 NETHER_GOLD_ORE, NETHER_QUARTZ_ORE, ANCIENT_DEBRIS -> "other_ore";
            default -> null;
        };
        if (oreKey == null) {
            return;
        }
        String basePath = "advanced-pickaxe.bonus." + oreKey;
        ConfigurationSection section = getConfig().getConfigurationSection(basePath);
        if (section == null) {
            return;
        }
        Location where = event.getBlockState().getLocation().add(0.5, 0.5, 0.5);
        for (String itemKey : section.getKeys(false)) {
            Material bonusMaterial = switch (itemKey.toLowerCase(Locale.ROOT)) {
                case "iron" -> Material.IRON_INGOT;
                case "gold" -> Material.GOLD_INGOT;
                case "diamond" -> Material.DIAMOND;
                default -> null;
            };
            if (bonusMaterial == null) {
                continue;
            }
            int extra = rollBonus(basePath + "." + itemKey);
            if (extra > 0) {
                where.getWorld().dropItemNaturally(where, new ItemStack(bonusMaterial, extra));
            }
        }
    }

    private int rollBonus(String base) {
        double chance = getConfig().getDouble(base + ".chance", 0.0);
        int min = Math.max(0, getConfig().getInt(base + ".min", 1));
        int max = Math.max(min, getConfig().getInt(base + ".max", min));
        if (random.nextDouble() >= chance) {
            return 0;
        }
        return min + random.nextInt(max - min + 1);
    }

    // ------------------------------------------------------------------
    // Back slot: wear a BackpackPlus backpack on your back
    //   /wearbag            wear the backpack you are holding (or take it off if hands are empty)
    //   /wearbag open       open the worn backpack
    //   /wearbag off        take it off
    //   Sneak + press F (swap hands) also opens the worn backpack.
    // ------------------------------------------------------------------

    private Object bpManager() {
        try {
            org.bukkit.plugin.Plugin bp = Bukkit.getPluginManager().getPlugin("BackpackPlus");
            if (bp == null || !bp.isEnabled()) {
                return null;
            }
            Class<?> c = Class.forName("pl.ziomalu.backpackplus.BackpackManager", true, bp.getClass().getClassLoader());
            return c.getMethod("getInstance").invoke(null);
        } catch (Throwable t) {
            return null;
        }
    }

    private boolean isBackpack(ItemStack stack) {
        if (stack == null || stack.getType().isAir() || !stack.hasItemMeta()) {
            return false;
        }
        try {
            Object m = bpManager();
            return m != null && (boolean) m.getClass().getMethod("isBackpackStack", ItemStack.class).invoke(m, stack);
        } catch (Throwable t) {
            return false;
        }
    }

    private void openWornBackpack(Player player) {
        ItemStack worn = getEquipped(player);
        if (worn == null) {
            player.sendMessage(Component.text("You are not wearing a backpack.", NamedTextColor.RED));
            return;
        }
        try {
            Object m = bpManager();
            UUID id = (UUID) m.getClass().getMethod("getBackpackUniqueId", ItemStack.class).invoke(m, worn);
            if (id == null) {
                player.sendMessage(Component.text("Open this backpack once in your hand first, then wear it.",
                        NamedTextColor.RED));
                return;
            }
            m.getClass().getMethod("addPlayerBackpackUsedStack", UUID.class, ItemStack.class)
                    .invoke(m, player.getUniqueId(), worn);
            m.getClass().getMethod("openPlayerBackpackByUniqueId", Player.class, UUID.class).invoke(m, player, id);
        } catch (Throwable t) {
            getLogger().warning("Could not open BackpackPlus backpack: " + t);
            player.sendMessage(Component.text("Could not open the backpack.", NamedTextColor.RED));
        }
    }

    private ItemStack getEquipped(Player player) {
        byte[] data = player.getPersistentDataContainer().get(equippedKey, PersistentDataType.BYTE_ARRAY);
        return data == null ? null : ItemStack.deserializeBytes(data);
    }

    private void setEquipped(Player player, ItemStack item) {
        if (item == null) {
            player.getPersistentDataContainer().remove(equippedKey);
        } else {
            player.getPersistentDataContainer().set(equippedKey, PersistentDataType.BYTE_ARRAY, item.serializeAsBytes());
        }
    }

    private void giveOrDrop(Player player, ItemStack item) {
        for (ItemStack left : player.getInventory().addItem(item).values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), left);
        }
    }

    private void wearHeldBackpack(Player player) {
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (!isBackpack(hand)) {
            if (getEquipped(player) != null) {
                takeOffBackpack(player);
            } else {
                player.sendMessage(Component.text("Hold a backpack and type /wearbag.", NamedTextColor.RED));
            }
            return;
        }
        ItemStack worn = hand.clone();
        worn.setAmount(1);
        ItemStack old = getEquipped(player);
        player.getInventory().setItemInMainHand(null);
        setEquipped(player, worn);
        if (old != null) {
            giveOrDrop(player, old);
        }
        spawnBackpackDisplay(player);
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_LEATHER, 1.0f, 1.0f);
        player.sendActionBar(Component.text("Backpack worn. Sneak + F or /wearbag open", NamedTextColor.GREEN));
    }

    private void takeOffBackpack(Player player) {
        ItemStack worn = getEquipped(player);
        if (worn == null) {
            player.sendMessage(Component.text("You are not wearing a backpack.", NamedTextColor.RED));
            return;
        }
        setEquipped(player, null);
        removeBackpackDisplay(player.getUniqueId());
        giveOrDrop(player, worn);
        player.sendMessage(Component.text("Backpack taken off.", NamedTextColor.GREEN));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        if (player.isSneaking() && getEquipped(player) != null) {
            event.setCancelled(true);
            openWornBackpack(player);
        }
    }

    @EventHandler
    public void onBackpackJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (player.isOnline()) {
                if (getEquipped(player) != null) {
                    spawnBackpackDisplay(player);
                }
            }
        }, 5L);
    }

    @EventHandler
    public void onBackpackQuit(PlayerQuitEvent event) {
        removeBackpackDisplay(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onBackpackDeath(PlayerDeathEvent event) {
        if (event.getKeepInventory()) {
            return;
        }
        Player player = event.getEntity();
        ItemStack worn = getEquipped(player);
        if (worn == null) {
            return;
        }
        event.getDrops().add(worn);
        setEquipped(player, null);
        removeBackpackDisplay(player.getUniqueId());
    }

    private void removeBackpackDisplay(UUID id) {
        ItemDisplay d = displays.remove(id);
        if (d != null) {
            d.remove();
        }
    }

    private void spawnBackpackDisplay(Player player) {
        removeBackpackDisplay(player.getUniqueId());
        ItemStack worn = getEquipped(player);
        if (worn == null) {
            return;
        }
        ItemStack icon = worn.clone();
        icon.setAmount(1);
        float scale = (float) getConfig().getDouble("backpack-display.scale", 0.9);
        ItemDisplay d = player.getWorld().spawn(player.getLocation(), ItemDisplay.class, e -> {
            e.setItemStack(icon);
            e.setPersistent(false);
            e.setTeleportDuration(2);
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(),
                    new Vector3f(scale, scale, scale), new AxisAngle4f()));
        });
        displays.put(player.getUniqueId(), d);
    }

    private void tickBackpacks() {
        if (displays.isEmpty()) {
            return;
        }
        double back = getConfig().getDouble("backpack-display.back-offset", 0.32);
        float yawOffset = (float) getConfig().getDouble("backpack-display.yaw-offset", 180.0);
        List<UUID> gone = new ArrayList<>();
        for (Map.Entry<UUID, ItemDisplay> entry : displays.entrySet()) {
            Player p = Bukkit.getPlayer(entry.getKey());
            ItemDisplay d = entry.getValue();
            if (p == null || !p.isOnline() || !d.isValid()) {
                gone.add(entry.getKey());
                continue;
            }
            boolean hidden = p.getGameMode() == GameMode.SPECTATOR || p.isDead()
                    || p.hasPotionEffect(PotionEffectType.INVISIBILITY) || p.isGliding() || p.isSwimming();
            d.setViewRange(hidden ? 0f : 1f);
            Location l = p.getLocation();
            double yawRad = Math.toRadians(l.getYaw());
            double y = l.getY() + (p.isSneaking() ? 0.95 : 1.1);
            d.teleport(new Location(l.getWorld(), l.getX() + Math.sin(yawRad) * back, y,
                    l.getZ() - Math.cos(yawRad) * back, l.getYaw() + yawOffset, 0f));
        }
        for (UUID id : gone) {
            removeBackpackDisplay(id);
        }
    }

    // ------------------------------------------------------------------
    // /customrecipes : read-only recipe viewer
    // ------------------------------------------------------------------

    private static final class RecipeHolder implements InventoryHolder {
        private final int page;

        RecipeHolder() {
            this(0);
        }

        RecipeHolder(int page) {
            this.page = page;
        }

        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    private ItemStack filler() {
        ItemStack pane = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = pane.getItemMeta();
        meta.displayName(Component.text(" "));
        pane.setItemMeta(meta);
        return pane;
    }

    private ItemStack backButton() {
        ItemStack arrow = new ItemStack(Material.ARROW);
        ItemMeta meta = arrow.getItemMeta();
        meta.displayName(Component.text("Back to all recipes", NamedTextColor.YELLOW)
                .decoration(TextDecoration.ITALIC, false));
        arrow.setItemMeta(meta);
        return arrow;
    }

    private void openRecipe(Player player, String id) {
        RecipeDef rd = RECIPES.get(id);
        ItemDef def = DEFS.get(id);
        if (rd == null || def == null) {
            return;
        }
        Inventory inv = Bukkit.createInventory(new RecipeHolder(), 45, Component.text("Recipe: " + def.name()));
        for (int i = 0; i < 45; i++) {
            inv.setItem(i, filler());
        }
        int[] gridStart = {11, 20, 29};
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                char c = row < rd.shape().length && col < rd.shape()[row].length() ? rd.shape()[row].charAt(col) : ' ';
                Material m = rd.ingredients().get(c);
                inv.setItem(gridStart[row] + col, m == null ? null : new ItemStack(m));
            }
        }
        inv.setItem(24, createItem(id));
        inv.setItem(40, backButton());
        player.openInventory(inv);
    }

    private void openRecipeMenu(Player player) {
        openRecipeMenu(player, 0);
    }

    private void openRecipeMenu(Player player, int page) {
        List<String> ids = new ArrayList<>(DEFS.keySet());
        int perPage = 45;
        int pages = Math.max(1, (ids.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(page, pages - 1));
        Inventory inv = Bukkit.createInventory(new RecipeHolder(page), 54,
                Component.text("Custom Item Recipes (" + (page + 1) + "/" + pages + ")"));
        for (int i = 45; i < 54; i++) {
            inv.setItem(i, filler());
        }
        for (int i = 0; i < perPage; i++) {
            int idx = page * perPage + i;
            if (idx < ids.size()) {
                inv.setItem(i, createItem(ids.get(idx)));
            }
        }
        if (page > 0) {
            ItemStack prev = new ItemStack(Material.SPECTRAL_ARROW);
            ItemMeta pm = prev.getItemMeta();
            pm.displayName(Component.text("Previous page", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false));
            prev.setItemMeta(pm);
            inv.setItem(45, prev);
        }
        if (page < pages - 1) {
            ItemStack next = new ItemStack(Material.SPECTRAL_ARROW);
            ItemMeta nm = next.getItemMeta();
            nm.displayName(Component.text("Next page", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false));
            next.setItemMeta(nm);
            inv.setItem(53, next);
        }
        player.openInventory(inv);
    }

    @EventHandler
    public void onRecipeClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof RecipeHolder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }
        ItemStack clicked = event.getCurrentItem();
        if (clicked != null && clicked.getType() == Material.SPECTRAL_ARROW
                && event.getView().getTopInventory().getHolder() instanceof RecipeHolder holder) {
            int target = event.getSlot() == 45 ? holder.page - 1 : holder.page + 1;
            Bukkit.getScheduler().runTask(this, () -> openRecipeMenu(player, target));
            return;
        }
        if (clicked != null && clicked.getType() == Material.ARROW) {
            Bukkit.getScheduler().runTask(this, () -> openRecipeMenu(player));
            return;
        }
        String id = itemId(clicked);
        if (id != null && DEFS.containsKey(id)) {
            Bukkit.getScheduler().runTask(this, () -> openRecipe(player, id));
        }
    }

    @EventHandler
    public void onRecipeDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof RecipeHolder) {
            event.setCancelled(true);
        }
    }

    // ------------------------------------------------------------------
    // /tditems give <player> <item> [amount]   |   /tditems reload
    // ------------------------------------------------------------------

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("wearbag")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Component.text("Players only.", NamedTextColor.RED));
                return true;
            }
            String sub = args.length >= 1 ? args[0].toLowerCase(Locale.ROOT) : "";
            switch (sub) {
                case "open" -> openWornBackpack(player);
                case "off" -> takeOffBackpack(player);
                default -> wearHeldBackpack(player);
            }
            return true;
        }
        if (command.getName().equalsIgnoreCase("customrecipes")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Component.text("Players only.", NamedTextColor.RED));
                return true;
            }
            if (args.length >= 1) {
                String id = args[0].toLowerCase(Locale.ROOT);
                if (DEFS.containsKey(id)) {
                    openRecipe(player, id);
                    return true;
                }
            }
            openRecipeMenu(player);
            return true;
        }
        if (args.length >= 1 && args[0].equalsIgnoreCase("reload")) {
            reloadConfig();
            sender.sendMessage(Component.text("ThunderdomeItems config reloaded.", NamedTextColor.GREEN));
            return true;
        }
        if (args.length < 3 || !args[0].equalsIgnoreCase("give")) {
            sender.sendMessage(Component.text("Usage: /tditems give <player> <item> [amount]", NamedTextColor.RED));
            sender.sendMessage(Component.text("Items: " + String.join(", ", DEFS.keySet()), NamedTextColor.GRAY));
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(Component.text("Player not found or not online: " + args[1], NamedTextColor.RED));
            return true;
        }
        String id = args[2].toLowerCase(Locale.ROOT);
        if (!DEFS.containsKey(id)) {
            sender.sendMessage(Component.text("Unknown item. Use: " + String.join(", ", DEFS.keySet()),
                    NamedTextColor.RED));
            return true;
        }
        int amount = 1;
        if (args.length >= 4) {
            try {
                amount = Math.max(1, Math.min(36, Integer.parseInt(args[3])));
            } catch (NumberFormatException ex) {
                sender.sendMessage(Component.text("Amount must be a number.", NamedTextColor.RED));
                return true;
            }
        }
        for (int i = 0; i < amount; i++) {
            Map<Integer, ItemStack> leftover = target.getInventory().addItem(createItem(id));
            for (ItemStack extra : leftover.values()) {
                target.getWorld().dropItemNaturally(target.getLocation(), extra);
            }
        }
        sender.sendMessage(Component.text("Gave " + amount + "x " + id + " to " + target.getName() + ".",
                NamedTextColor.GREEN));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (command.getName().equalsIgnoreCase("wearbag")) {
            if (args.length == 1) {
                for (String o : List.of("open", "off")) {
                    if (o.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                        out.add(o);
                    }
                }
            }
            return out;
        }
        if (command.getName().equalsIgnoreCase("customrecipes")) {
            if (args.length == 1) {
                for (String s : DEFS.keySet()) {
                    if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                        out.add(s);
                    }
                }
            }
            return out;
        }
        if (args.length == 1) {
            for (String s : List.of("give", "reload")) {
                if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                    out.add(s);
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))) {
                    out.add(p.getName());
                }
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            for (String s : DEFS.keySet()) {
                if (s.startsWith(args[2].toLowerCase(Locale.ROOT))) {
                    out.add(s);
                }
            }
        }
        return out;
    }
}
