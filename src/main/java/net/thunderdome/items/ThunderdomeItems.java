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
                    line("Ignores all armor.", NamedTextColor.AQUA)));
        } else if (PICKAXE.equals(id)) {
            item = new ItemStack(Material.DIAMOND_PICKAXE);
            meta = item.getItemMeta();
            meta.displayName(Component.text("Advanced Pickaxe", NamedTextColor.GOLD, TextDecoration.BOLD)
                    .decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(
                    line("Diamond pickaxe stats.", NamedTextColor.GRAY),
                    line("Auto-smelts ores.", NamedTextColor.GOLD),
                    line("Bonus iron, gold and diamonds.", NamedTextColor.YELLOW)));
        } else {
            return null;
        }
        meta.setItemModel(new NamespacedKey("thunderdome", id));
        meta.getPersistentDataContainer().set(idKey, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }

    public boolean isItem(ItemStack stack, String id) {
        if (stack == null || stack.getType().isAir() || !stack.hasItemMeta()) {
            return false;
        }
        String value = stack.getItemMeta().getPersistentDataContainer().get(idKey, PersistentDataType.STRING);
        return id.equals(value);
    }

    // ------------------------------------------------------------------
    // Recipes
    // ------------------------------------------------------------------

    private void registerRecipes() {
        NamespacedKey swordKey = new NamespacedKey(this, PIERCING);
        Bukkit.removeRecipe(swordKey);
        ShapedRecipe sword = new ShapedRecipe(swordKey, createItem(PIERCING));
        sword.shape("PDP", "PDP", "S S");
        sword.setIngredient('P', Material.PRISMARINE_SHARD);
        sword.setIngredient('D', Material.DIAMOND);
        sword.setIngredient('S', Material.STICK);
        Bukkit.addRecipe(sword);
        recipeKeys.add(swordKey);

        NamespacedKey pickKey = new NamespacedKey(this, PICKAXE);
        Bukkit.removeRecipe(pickKey);
        ShapedRecipe pick = new ShapedRecipe(pickKey, createItem(PICKAXE));
        pick.shape("IDI", "ISD", " S ");
        pick.setIngredient('I', Material.IRON_INGOT);
        pick.setIngredient('D', Material.DIAMOND);
        pick.setIngredient('S', Material.STICK);
        Bukkit.addRecipe(pick);
        recipeKeys.add(pickKey);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        event.getPlayer().discoverRecipes(recipeKeys);
    }

    // ------------------------------------------------------------------
    // Piercing Sword: melee damage ignores armor
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPiercingHit(EntityDamageByEntityEvent event) {
        if (applyingPiercing) {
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

        double damage = event.getDamage();
        event.setCancelled(true);

        DamageSource source = DamageSource.builder(DamageType.MAGIC)
                .withCausingEntity(player)
                .withDirectEntity(player)
                .build();

        applyingPiercing = true;
        try {
            target.damage(damage, source);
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

        // Bonus drops: each ore can also randomly drop extra iron, gold and diamonds.
        if (tool.getEnchantmentLevel(Enchantment.SILK_TOUCH) > 0) {
            return;
        }
        String oreKey = switch (event.getBlockState().getType()) {
            case IRON_ORE, DEEPSLATE_IRON_ORE -> "iron_ore";
            case GOLD_ORE, DEEPSLATE_GOLD_ORE -> "gold_ore";
            case DIAMOND_ORE, DEEPSLATE_DIAMOND_ORE -> "diamond_ore";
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
    // /customrecipes : read-only recipe viewer
    // ------------------------------------------------------------------

    private static final class RecipeHolder implements InventoryHolder {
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

    private void openRecipe(Player player, String id) {
        String[] shape;
        Map<Character, Material> map = new java.util.HashMap<>();
        String title;
        if (PIERCING.equals(id)) {
            shape = new String[] {"PDP", "PDP", "S S"};
            map.put('P', Material.PRISMARINE_SHARD);
            map.put('D', Material.DIAMOND);
            map.put('S', Material.STICK);
            title = "Recipe: Piercing Sword";
        } else if (PICKAXE.equals(id)) {
            shape = new String[] {"IDI", "ISD", " S "};
            map.put('I', Material.IRON_INGOT);
            map.put('D', Material.DIAMOND);
            map.put('S', Material.STICK);
            title = "Recipe: Advanced Pickaxe";
        } else {
            return;
        }
        Inventory inv = Bukkit.createInventory(new RecipeHolder(), 45, Component.text(title));
        for (int i = 0; i < 45; i++) {
            inv.setItem(i, filler());
        }
        int[] gridStart = {11, 20, 29};
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                char c = shape[row].charAt(col);
                Material m = map.get(c);
                inv.setItem(gridStart[row] + col, m == null ? null : new ItemStack(m));
            }
        }
        inv.setItem(24, createItem(id));
        player.openInventory(inv);
    }

    private void openRecipeMenu(Player player) {
        Inventory inv = Bukkit.createInventory(new RecipeHolder(), 27, Component.text("Custom Item Recipes"));
        for (int i = 0; i < 27; i++) {
            inv.setItem(i, filler());
        }
        inv.setItem(11, createItem(PIERCING));
        inv.setItem(15, createItem(PICKAXE));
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
        if (isItem(clicked, PIERCING)) {
            Bukkit.getScheduler().runTask(this, () -> openRecipe(player, PIERCING));
        } else if (isItem(clicked, PICKAXE)) {
            Bukkit.getScheduler().runTask(this, () -> openRecipe(player, PICKAXE));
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
        if (command.getName().equalsIgnoreCase("customrecipes")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Component.text("Players only.", NamedTextColor.RED));
                return true;
            }
            if (args.length >= 1) {
                String id = args[0].toLowerCase(Locale.ROOT);
                if (id.equals(PIERCING) || id.equals(PICKAXE)) {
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
            sender.sendMessage(Component.text("Usage: /tditems give <player> <piercing_sword|advanced_pickaxe> [amount]",
                    NamedTextColor.RED));
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(Component.text("Player not found or not online: " + args[1], NamedTextColor.RED));
            return true;
        }
        String id = args[2].toLowerCase(Locale.ROOT);
        if (!id.equals(PIERCING) && !id.equals(PICKAXE)) {
            sender.sendMessage(Component.text("Unknown item. Use piercing_sword or advanced_pickaxe.", NamedTextColor.RED));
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
        if (command.getName().equalsIgnoreCase("customrecipes")) {
            if (args.length == 1) {
                for (String s : List.of(PIERCING, PICKAXE)) {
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
            for (String s : List.of(PIERCING, PICKAXE)) {
                if (s.startsWith(args[2].toLowerCase(Locale.ROOT))) {
                    out.add(s);
                }
            }
        }
        return out;
    }
}
