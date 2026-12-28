package com.reefcore;

import com.reefcore.mods.*;
import com.reefcore.mods.Module;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Direction;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** The list of every module, in menu order. */
public final class Modules {
    private static final List<Module> ALL = new ArrayList<>();
    private static final List<HudModule> HUD = new ArrayList<>();
    private static final long START = System.currentTimeMillis();
    private static int slot = 0;   // default position slots for the small panels

    private Modules() {}

    private static int px() { return 140 + (slot / 12) * 130; }
    private static int py() { return 4 + (slot % 12) * 18; }

    private static void add(Module m) {
        ALL.add(m);
        if (m instanceof HudModule h) HUD.add(h);
    }

    /** Add a panel and give the next one a fresh default spot. */
    private static void addSlot(HudModule m) { add(m); slot++; }

    private static void lam(String id, String name, String desc, Section s, boolean on, String label,
                            java.util.function.Function<net.minecraft.client.MinecraftClient, String> f) {
        add(new LambdaHud(id, name, desc, s, px(), py(), on, label, f));
        slot++;
    }

    private static String cap(String s) {
        String t = s.toLowerCase().replace('_', ' ');
        return t.substring(0, 1).toUpperCase() + t.substring(1);
    }

    public static void init() {
        if (!ALL.isEmpty()) return;
        DateTimeFormatter clock = DateTimeFormatter.ofPattern("HH:mm");

        // ================= COMBAT =================
        add(new Combat.Cps(4, 22));
        add(new Combat.Keystrokes(4, 80));
        addSlot(new Combat.ComboCounter(px(), py()));
        addSlot(new Combat.ReachDisplay(px(), py()));
        addSlot(new Combat.AttackCooldown(px(), py()));
        addSlot(new Combat.HitCounter(px(), py()));
        addSlot(new Combat.LastDamage(px(), py()));
        addSlot(new Combat.KillCounter(px(), py()));
        addSlot(new Combat.CritIndicator(px(), py()));
        addSlot(new Combat.TargetInfo(px(), py()));
        addSlot(new Combat.TargetRange(px(), py()));
        addSlot(new Combat.TargetArmor(px(), py()));
        addSlot(new Combat.ClosestPlayer(px(), py()));
        addSlot(new Combat.NearbyPlayers(px(), py()));
        addSlot(new Combat.HurtTime(px(), py()));

        // ================= GEAR =================
        add(new Combat.ArmorStatus(4, 162));
        addSlot(new Utility.ArmorWarning(px(), py()));
        addSlot(new Utility.LowHealth(px(), py()));
        addSlot(new Utility.Potions(px(), py()));
        addSlot(new Combat.PvpItems(px(), py()));
        lam("totemcount", "Totem Counter", "Totems remaining in your inventory.", Section.GEAR, false, "Totems", mc -> {
            int n = 0; var inv = mc.player.getInventory();
            for (int i = 0; i < inv.size(); i++) if (inv.getStack(i).isOf(Items.TOTEM_OF_UNDYING)) n += inv.getStack(i).getCount();
            return String.valueOf(n);
        });
        lam("crystalcount", "Crystal Counter", "End crystals remaining in your inventory.", Section.GEAR, false, "Crystals", mc -> {
            int n = 0; var inv = mc.player.getInventory();
            for (int i = 0; i < inv.size(); i++) if (inv.getStack(i).isOf(Items.END_CRYSTAL)) n += inv.getStack(i).getCount();
            return String.valueOf(n);
        });
        lam("obsidiancount", "Obsidian Counter", "Obsidian blocks remaining in your inventory.", Section.GEAR, false, "Obsidian", mc -> {
            int n = 0; var inv = mc.player.getInventory();
            for (int i = 0; i < inv.size(); i++) if (inv.getStack(i).isOf(Items.OBSIDIAN)) n += inv.getStack(i).getCount();
            return String.valueOf(n);
        });
        lam("anchorcount", "Anchor Counter", "Respawn anchors remaining in your inventory.", Section.GEAR, false, "Anchors", mc -> {
            int n = 0; var inv = mc.player.getInventory();
            for (int i = 0; i < inv.size(); i++) if (inv.getStack(i).isOf(Items.RESPAWN_ANCHOR)) n += inv.getStack(i).getCount();
            return String.valueOf(n);
        });
        lam("pearlcount", "Pearl Counter", "Ender pearls remaining in your inventory.", Section.GEAR, false, "Pearls", mc -> {
            int n = 0; var inv = mc.player.getInventory();
            for (int i = 0; i < inv.size(); i++) if (inv.getStack(i).isOf(Items.ENDER_PEARL)) n += inv.getStack(i).getCount();
            return String.valueOf(n);
        });
        lam("gapplecount", "Golden Apple Counter", "Golden apples and enchanted golden apples remaining.", Section.GEAR, false, "Gapples", mc -> {
            int n = 0; var inv = mc.player.getInventory();
            for (int i = 0; i < inv.size(); i++) {
                var stack = inv.getStack(i);
                if (stack.isOf(Items.GOLDEN_APPLE) || stack.isOf(Items.ENCHANTED_GOLDEN_APPLE)) n += stack.getCount();
            }
            return String.valueOf(n);
        });
        lam("xpcount", "XP Bottle Counter", "Experience bottles remaining in your inventory.", Section.GEAR, false, "XP Bottles", mc -> {
            int n = 0; var inv = mc.player.getInventory();
            for (int i = 0; i < inv.size(); i++) if (inv.getStack(i).isOf(Items.EXPERIENCE_BOTTLE)) n += inv.getStack(i).getCount();
            return String.valueOf(n);
        });
        lam("rocketcount", "Rocket Counter", "Firework rockets remaining in your inventory.", Section.GEAR, false, "Rockets", mc -> {
            int n = 0; var inv = mc.player.getInventory();
            for (int i = 0; i < inv.size(); i++) if (inv.getStack(i).isOf(Items.FIREWORK_ROCKET)) n += inv.getStack(i).getCount();
            return String.valueOf(n);
        });
        addSlot(new Combat.ArrowCounter(px(), py()));
        addSlot(new Combat.BowCharge(px(), py()));
        lam("offhand", "Offhand Item", "Shows the item in your offhand.", Section.GEAR, false, "Offhand", mc -> {
            ItemStack s = mc.player.getOffHandStack();
            return s.isEmpty() ? "Empty" : s.getName().getString() + (s.getCount() > 1 ? " x" + s.getCount() : "");
        });
        lam("armorpercent", "Armor Durability", "Lowest remaining durability across equipped armor.", Section.GEAR, false, "Armor", mc -> {
            int lowest = 100; boolean found = false;
            for (var slot : new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET }) {
                ItemStack s = mc.player.getEquippedStack(slot);
                if (!s.isEmpty() && s.isDamageable()) {
                    found = true;
                    lowest = Math.min(lowest, (s.getMaxDamage() - s.getDamage()) * 100 / s.getMaxDamage());
                }
            }
            return found ? lowest + "%" : "No armor";
        });
        lam("shieldcount", "Shield Counter", "Shields remaining in your inventory.", Section.GEAR, false, "Shields", mc -> {
            int n = 0; var inv = mc.player.getInventory();
            for (int i = 0; i < inv.size(); i++) if (inv.getStack(i).isOf(Items.SHIELD)) n += inv.getStack(i).getCount();
            return String.valueOf(n);
        });
        lam("totemoffhand", "Offhand Totem", "Shows whether a totem is equipped in your offhand.", Section.GEAR, false, "Offhand Totem", mc ->
                mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING) ? "READY" : "NOT EQUIPPED");
        lam("hotbaritems", "Hotbar Item Count", "Counts the item in your selected hotbar slot across inventory.", Section.GEAR, false, "Hotbar", mc -> {
            ItemStack held = mc.player.getMainHandStack();
            if (held.isEmpty()) return "Empty";
            int n = 0; var inv = mc.player.getInventory();
            for (int i = 0; i < inv.size(); i++) if (inv.getStack(i).isOf(held.getItem())) n += inv.getStack(i).getCount();
            return n + "x " + held.getName().getString();
        });

        // ================= HUD =================
        add(new LambdaHud("fps", "FPS", "Frames per second.", Section.HUD, 4, 4, true, "FPS",
                mc -> String.valueOf(mc.getCurrentFps())));
        add(new LambdaHud("coords", "Coordinates", "Your X, Y and Z.", Section.HUD, 4, 40, true, "XYZ",
                mc -> (int) Math.floor(mc.player.getX()) + "  " + (int) Math.floor(mc.player.getY()) + "  " + (int) Math.floor(mc.player.getZ())));
        add(new LambdaHud("ping", "Ping", "Latency to the server.", Section.HUD, 4, 58, true, "Ping",
                mc -> {
                    if (mc.getNetworkHandler() == null) return "--";
                    var e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                    return e == null ? "--" : e.getLatency() + " ms";
                }));
        lam("direction", "Direction", "Which way you're facing.", Section.HUD, false, "Facing", mc -> {
            Direction d = mc.player.getHorizontalFacing();
            int yaw = (int) (((mc.player.getYaw() % 360) + 360) % 360);
            return cap(d.name()) + " (" + yaw + ")";
        });
        lam("biome", "Biome", "The biome you're standing in.", Section.HUD, false, "Biome", mc ->
                mc.world.getBiome(mc.player.getBlockPos()).getKey().map(k -> k.getValue().getPath()).orElse("unknown").replace('_', ' '));
        lam("clock", "Real Clock", "The time in the real world.", Section.HUD, false, "Time", mc -> LocalTime.now().format(clock));
        lam("day", "Day Counter", "How many days the world has run.", Section.HUD, false, "Day", mc -> String.valueOf(mc.world.getTime() / 24000L + 1));
        addSlot(new Info.Speed(px(), py()));
        lam("server", "Server Address", "The server you're connected to.", Section.HUD, false, "Server", mc -> {
            var si = mc.getCurrentServerEntry();
            return si == null ? "Singleplayer" : si.address;
        });
        lam("memory", "Memory", "Game memory use.", Section.HUD, false, "RAM", mc -> {
            Runtime r = Runtime.getRuntime();
            return ((r.totalMemory() - r.freeMemory()) / 1048576L) + " / " + (r.maxMemory() / 1048576L) + " MB";
        });
        lam("players", "Player Count", "Players currently online.", Section.HUD, false, "Online", mc ->
                mc.getNetworkHandler() == null ? null : String.valueOf(mc.getNetworkHandler().getPlayerList().size()));
        lam("weather", "Weather", "Clear, rain or storm.", Section.HUD, false, "Weather", mc ->
                mc.world.isThundering() ? "Storm" : (mc.world.isRaining() ? "Rain" : "Clear"));
        lam("light", "Light Level", "Light at your feet.", Section.HUD, false, "Light", mc -> String.valueOf(mc.world.getLightLevel(mc.player.getBlockPos())));
        lam("hunger", "Hunger", "Food and saturation.", Section.HUD, false, "Food", mc ->
                mc.player.getHungerManager().getFoodLevel() + "  (sat " + String.format("%.1f", mc.player.getHungerManager().getSaturationLevel()) + ")");
        lam("health", "Health", "Your hearts as a number.", Section.HUD, false, "HP", mc -> {
            float abs = mc.player.getAbsorptionAmount();
            return String.format("%.1f", mc.player.getHealth()) + (abs > 0 ? " +" + String.format("%.1f", abs) : "");
        });
        lam("xp", "XP Level", "Your experience level.", Section.HUD, false, "XP", mc -> String.valueOf(mc.player.experienceLevel));
        lam("air", "Air Meter", "Seconds of breath left while underwater.", Section.HUD, false, "Air", mc -> {
            int air = mc.player.getAir(), max = mc.player.getMaxAir();
            return air >= max ? null : String.format("%.1fs", air / 20.0);
        });
        lam("gamemode", "Game Mode", "Survival, creative and so on.", Section.HUD, false, "Mode", mc ->
                mc.interactionManager == null ? null : cap(mc.interactionManager.getCurrentGameMode().name()));
        lam("chunk", "Chunk", "Which chunk you're in.", Section.HUD, false, "Chunk", mc ->
                ((int) Math.floor(mc.player.getX()) >> 4) + ", " + ((int) Math.floor(mc.player.getZ()) >> 4));
        lam("portal", "Portal Coordinates", "Where you'd arrive through a nether portal.", Section.HUD, false, "Portal", mc -> {
            boolean nether = mc.world.getRegistryKey().getValue().getPath().equals("the_nether");
            double x = mc.player.getX(), z = mc.player.getZ();
            return nether ? ((int) Math.floor(x * 8)) + " " + ((int) Math.floor(z * 8)) : ((int) Math.floor(x / 8)) + " " + ((int) Math.floor(z / 8));
        });
        lam("session", "Session Timer", "How long you've been playing.", Section.HUD, false, "Session", mc -> {
            long s = (System.currentTimeMillis() - START) / 1000;
            return (s / 3600) + ":" + String.format("%02d", (s / 60) % 60) + ":" + String.format("%02d", s % 60);
        });
        lam("helditem", "Held Item", "Name of the item in your hand.", Section.HUD, false, "Holding", mc -> {
            ItemStack s = mc.player.getMainHandStack();
            return s.isEmpty() ? null : s.getName().getString();
        });

        lam("compass", "Compass", "An eight-direction compass with your heading.", Section.HUD, false, "Compass", mc -> {
            int yaw = Math.floorMod(Math.round(mc.player.getYaw()), 360);
            String[] directions = { "S", "SW", "W", "NW", "N", "NE", "E", "SE" };
            return directions[Math.floorMod(Math.round(yaw / 45.0f), 8)] + "  " + yaw + "°";
        });
        lam("active", "Active Modules", "A live list of enabled non-HUD modules.", Section.HUD, false, "Active", mc ->
                ALL.stream().filter(m -> m.enabled && !(m instanceof HudModule))
                        .map(m -> m.name).sorted(String.CASE_INSENSITIVE_ORDER)
                        .limit(6).collect(java.util.stream.Collectors.joining("  •  ")));

        // ================= UTILITY =================
        add(new Utility.AutoSprint());
        add(new Utility.Zoom());
        lam("movement", "Movement Status", "Sprinting, sneaking or flying.", Section.UTILITY, false, "Move", mc ->
                mc.player.getAbilities().flying ? "Flying" : (mc.player.isSneaking() ? "Sneaking" : (mc.player.isSprinting() ? "Sprinting" : "Walking")));
        lam("itemcount", "Item Counter", "How many of your held item you carry.", Section.UTILITY, false, "Items", mc -> {
            ItemStack held = mc.player.getMainHandStack();
            if (held.isEmpty()) return null;
            int n = 0;
            var inv = mc.player.getInventory();
            for (int i = 0; i < inv.size(); i++) {
                ItemStack s = inv.getStack(i);
                if (s.isOf(held.getItem())) n += s.getCount();
            }
            return n + "x " + held.getName().getString();
        });
        lam("helddur", "Held Durability", "Uses left on the item in your hand.", Section.UTILITY, false, "Durability", mc -> {
            ItemStack s = mc.player.getMainHandStack();
            if (s.isEmpty() || !s.isDamageable()) return null;
            return (s.getMaxDamage() - s.getDamage()) + "/" + s.getMaxDamage();
        });
        lam("freeslots", "Free Slots", "Empty slots left in your inventory.", Section.UTILITY, false, "Free", mc -> {
            int n = 0;
            var inv = mc.player.getInventory();
            for (int i = 0; i < 36; i++) if (inv.getStack(i).isEmpty()) n++;
            return String.valueOf(n);
        });
        lam("pitch", "Pitch", "Your vertical camera angle.", Section.UTILITY, false, "Pitch", mc -> String.format("%.1f°", mc.player.getPitch()));
        lam("yaw", "Yaw", "Your horizontal camera angle.", Section.UTILITY, false, "Yaw", mc -> String.format("%.1f°", mc.player.getYaw()));
        lam("velocity", "Velocity", "Your current movement speed in blocks per second.", Section.UTILITY, false, "Velocity", mc -> {
            var v = mc.player.getVelocity();
            return String.format("%.2f b/s", Math.sqrt(v.x * v.x + v.z * v.z) * 20.0);
        });
        lam("dimension", "Dimension", "The dimension you're currently in.", Section.UTILITY, false, "Dimension", mc ->
                cap(mc.world.getRegistryKey().getValue().getPath()));
        lam("worldtime", "World Time", "In-game time in 24-hour format.", Section.UTILITY, false, "World Time", mc -> {
            long t = Math.floorMod(mc.world.getTimeOfDay() + 6000L, 24000L);
            return String.format("%02d:%02d", (t / 1000) % 24, (t % 1000) * 60 / 1000);
        });
        lam("foodlevel", "Food Level", "Your current hunger points.", Section.UTILITY, false, "Hunger", mc -> mc.player.getHungerManager().getFoodLevel() + "/20");
        lam("absorption", "Absorption", "Your temporary absorption health.", Section.UTILITY, false, "Absorption", mc -> String.format("%.1f", mc.player.getAbsorptionAmount()));
        lam("offhandcount", "Offhand Stack", "Count of the item held in your offhand.", Section.UTILITY, false, "Offhand", mc -> {
            ItemStack s = mc.player.getOffHandStack();
            return s.isEmpty() ? "Empty" : s.getCount() + "x " + s.getName().getString();
        });
    }

    public static List<Module> all() { return ALL; }
    public static List<HudModule> hud() { return HUD; }

    public static List<Module> bySection(Section s) {
        List<Module> out = new ArrayList<>();
        for (Module m : ALL) if (m.section == s) out.add(m);
        return out;
    }
}
