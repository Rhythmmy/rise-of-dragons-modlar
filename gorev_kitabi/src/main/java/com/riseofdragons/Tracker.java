package com.riseofdragons;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.CommandEvent;
import net.neoforged.neoforge.event.entity.living.AnimalTameEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/** Butun gorevler burada otomatik takip edilir. Elle isaretleme yoktur. */
public final class Tracker {
    private static final Set<String> DRAGONS = Set.of(
            "bookofdragons:deadlynadder", "bookofdragons:gronckle", "bookofdragons:hideous_zippleback",
            "bookofdragons:monstrousnightmare", "bookofdragons:nightfury", "bookofdragons:skrill",
            "bookofdragons:speed_stinger", "bookofdragons:terrible_terror",
            "bookofdragons:whispering_death", "bookofdragons:hobgobbler");

    private static final Set<UUID> DIRTY = new HashSet<>();
    private static final Map<UUID, Vec3> LAST_POS = new HashMap<>();
    private static final Map<UUID, Double> DISTANCE_REST = new HashMap<>();
    private static final Map<UUID, Long> LAST_TOUCH = new HashMap<>();
    private static final Map<UUID, List<QuestBook.Quest>> JUST_DONE = new HashMap<>();
    private static final Map<String, List<Stat<?>>> STAT_CACHE = new HashMap<>();

    // ---------------------------------------------------------------- veri

    private static CompoundTag root(ServerPlayer player) {
        return player.getData(RiseOfDragons.PROGRESS);
    }

    private static CompoundTag child(CompoundTag parent, String name) {
        CompoundTag tag = parent.getCompound(name);
        parent.put(name, tag);
        return tag;
    }

    private static boolean isDone(ServerPlayer player, String id) {
        return child(root(player), "done").getBoolean(id);
    }

    private static int doneCount(ServerPlayer player) {
        return child(root(player), "done").getAllKeys().size();
    }

    private static void sync(ServerPlayer player) {
        CompoundTag mine = root(player);
        CompoundTag out = new CompoundTag();
        out.put("done", child(mine, "done").copy());
        out.put("count", child(mine, "count").copy());
        PacketDistributor.sendToPlayer(player, new Net.Sync(out));
    }

    private static void progress(ServerPlayer player, QuestBook.Quest quest, int value) {
        CompoundTag counts = child(root(player), "count");
        int capped = Math.max(0, Math.min(value, quest.task.count));
        if (capped != counts.getInt(quest.id)) {
            counts.putInt(quest.id, capped);
            DIRTY.add(player.getUUID());
        }
        if (value >= quest.task.count) {
            complete(player, quest);
        }
    }

    private static void add(ServerPlayer player, QuestBook.Quest quest, int amount) {
        progress(player, quest, child(root(player), "count").getInt(quest.id) + amount);
    }

    private static void addUnique(ServerPlayer player, QuestBook.Quest quest, String key) {
        CompoundTag seen = child(child(root(player), "seen"), quest.id);
        if (!seen.contains(key)) {
            seen.putBoolean(key, true);
        }
        progress(player, quest, seen.getAllKeys().size());
    }

    private static void complete(ServerPlayer player, QuestBook.Quest quest) {
        if (isDone(player, quest.id)) {
            return;
        }
        child(root(player), "done").putBoolean(quest.id, true);
        child(root(player), "count").putInt(quest.id, quest.task.count);
        DIRTY.add(player.getUUID());

        player.giveExperiencePoints(quest.xp);
        JUST_DONE.computeIfAbsent(player.getUUID(), k -> new ArrayList<>()).add(quest);
    }

    private static void announce(ServerPlayer player) {
        // Bildirimler istemcide gosterilir (ClientState.update).
        JUST_DONE.remove(player.getUUID());
    }

    private static List<QuestBook.Quest> open(ServerPlayer player, String type) {
        List<QuestBook.Quest> out = new ArrayList<>();
        for (QuestBook.Quest q : QuestBook.quests) {
            if (q.task.type.equals(type) && !isDone(player, q.id)) {
                out.add(q);
            }
        }
        return out;
    }

    // ---------------------------------------------------------------- eslestirme

    private static String id(Entity entity) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
    }

    private static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static boolean matches(List<String> specs, ItemStack stack) {
        return Match.any(specs, id(stack), rl -> stack.is(TagKey.create(Registries.ITEM, rl)));
    }

    private static boolean matches(String spec, ItemStack stack) {
        return Match.one(spec, id(stack), rl -> stack.is(TagKey.create(Registries.ITEM, rl)));
    }

    private static boolean matches(List<String> specs, BlockState state) {
        String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        return Match.any(specs, name, rl -> state.is(TagKey.create(Registries.BLOCK, rl)));
    }

    private static boolean matches(List<String> specs, Entity entity) {
        return Match.any(specs, id(entity), rl -> entity.getType().is(TagKey.create(Registries.ENTITY_TYPE, rl)));
    }

    /** Evcil canlinin sahibi (vanilya OwnableEntity ya da modun kendi getOwnerUUID metodu). */
    private static UUID ownerOf(Entity entity) {
        if (entity instanceof OwnableEntity own) {
            return own.getOwnerUUID();
        }
        try {
            Object v = entity.getClass().getMethod("getOwnerUUID").invoke(entity);
            return v instanceof UUID u ? u : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static boolean isDragon(Entity entity) {
        return entity != null && DRAGONS.contains(id(entity));
    }

    private static boolean isBaby(Entity entity) {
        return entity instanceof LivingEntity living && living.isBaby();
    }

    private static List<Entity> dragonsNear(ServerPlayer player, double radius) {
        return player.level().getEntities(player, player.getBoundingBox().inflate(radius), Tracker::isDragon);
    }

    private static boolean advancementDone(ServerPlayer player, String name) {
        ResourceLocation rl = ResourceLocation.tryParse(name);
        if (rl == null) {
            return false;
        }
        AdvancementHolder holder = player.getServer().getAdvancements().get(rl);
        return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
    }

    private static List<ItemStack> inventory(ServerPlayer player) {
        List<ItemStack> found = new ArrayList<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty()) {
                found.add(stack);
            }
        }
        return found;
    }

    private static int armorMatching(ServerPlayer player, List<String> specs) {
        int n = 0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != EquipmentSlot.Type.HUMANOID_ARMOR) {
                continue;
            }
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty() && matches(specs, stack)) {
                n++;
            }
        }
        return n;
    }

    /** Istatistik gorevleri icin hangi sayaclarin toplanacagi (sunucu basinda hesaplanir). */
    private static List<Stat<?>> stats(QuestBook.Quest quest) {
        return STAT_CACHE.computeIfAbsent(quest.id, k -> {
            List<Stat<?>> out = new ArrayList<>();
            List<String> specs = quest.task.items;
            switch (quest.task.stat == null ? "" : quest.task.stat) {
                case "killed" -> {
                    for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
                        String name = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
                        Predicate<ResourceLocation> tag = rl -> type.is(TagKey.create(Registries.ENTITY_TYPE, rl));
                        if (Match.any(specs, name, tag)) {
                            out.add(Stats.ENTITY_KILLED.get(type));
                        }
                    }
                }
                case "crafted", "picked_up", "used" -> {
                    for (Item item : BuiltInRegistries.ITEM) {
                        String name = BuiltInRegistries.ITEM.getKey(item).toString();
                        @SuppressWarnings("deprecation")
                        Holder<Item> holder = item.builtInRegistryHolder();
                        if (Match.any(specs, name, rl -> holder.is(TagKey.create(Registries.ITEM, rl)))) {
                            out.add(switch (quest.task.stat) {
                                case "crafted" -> Stats.ITEM_CRAFTED.get(item);
                                case "used" -> Stats.ITEM_USED.get(item);
                                default -> Stats.ITEM_PICKED_UP.get(item);
                            });
                        }
                    }
                }
                case "mined" -> {
                    for (Block block : BuiltInRegistries.BLOCK) {
                        String name = BuiltInRegistries.BLOCK.getKey(block).toString();
                        @SuppressWarnings("deprecation")
                        Holder<Block> holder = block.builtInRegistryHolder();
                        if (Match.any(specs, name, rl -> holder.is(TagKey.create(Registries.BLOCK, rl)))) {
                            out.add(Stats.BLOCK_MINED.get(block));
                        }
                    }
                }
                case "custom" -> {
                    for (String s : specs) {
                        ResourceLocation rl = ResourceLocation.tryParse(s);
                        if (rl != null && BuiltInRegistries.CUSTOM_STAT.containsKey(rl)) {
                            out.add(Stats.CUSTOM.get(BuiltInRegistries.CUSTOM_STAT.get(rl)));
                        }
                    }
                }
                default -> {
                }
            }
            return out;
        });
    }

    private static int statTotal(ServerPlayer player, QuestBook.Quest quest) {
        long sum = 0;
        for (Stat<?> stat : stats(quest)) {
            sum += player.getStats().getValue(stat);
        }
        return (int) Math.min(Integer.MAX_VALUE, sum);
    }

    private static void scanStructures(ServerPlayer player, List<QuestBook.Quest> quests) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = player.blockPosition();
        Map<Structure, it.unimi.dsi.fastutil.longs.LongSet> all = level.structureManager().getAllStructuresAt(pos);
        if (all.isEmpty()) {
            return;
        }
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (Structure structure : all.keySet()) {
            if (!level.structureManager().getStructureAt(pos, structure).isValid()) {
                continue;
            }
            ResourceLocation key = registry.getKey(structure);
            if (key == null) {
                continue;
            }
            String name = key.toString();
            for (QuestBook.Quest q : quests) {
                if (Match.any(q.task.items, name, null)) {
                    addUnique(player, q, name);
                }
            }
        }
    }

    private static boolean nearBlock(ServerPlayer player, List<String> specs) {
        Level level = player.level();
        BlockPos center = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-3, -2, -3), center.offset(3, 3, 3))) {
            if (matches(specs, level.getBlockState(pos))) {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- saniyelik kontrol

    public static void onServerStarted(ServerStartedEvent event) {
        STAT_CACHE.clear();
    }

    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) {
            return;
        }
        List<ItemStack> items = inventory(player);
        List<Entity> near = dragonsNear(player, 32);
        Entity vehicle = player.getVehicle();
        boolean riding = isDragon(vehicle);
        ServerLevel level = player.serverLevel();

        int blocks = 0;
        if (riding) {
            Vec3 now = vehicle.position();
            Vec3 before = LAST_POS.put(player.getUUID(), now);
            if (before != null) {
                double step = Math.hypot(now.x - before.x, now.z - before.z);
                if (step < 200) {
                    double total = DISTANCE_REST.getOrDefault(player.getUUID(), 0.0) + step;
                    blocks = (int) total;
                    DISTANCE_REST.put(player.getUUID(), total - blocks);
                }
            }
        } else {
            LAST_POS.remove(player.getUUID());
        }

        List<QuestBook.Quest> structureQuests = new ArrayList<>();
        List<Entity> nearby = null;
        List<Entity> nearby32 = null;
        for (QuestBook.Quest quest : QuestBook.quests) {
            if (isDone(player, quest.id)) {
                continue;
            }
            QuestBook.Task task = quest.task;
            switch (task.type) {
                case "adv" -> {
                    if (advancementDone(player, task.adv)) {
                        complete(player, quest);
                    }
                }
                case "adv_any" -> {
                    int n = 0;
                    for (String a : task.advs) {
                        if (advancementDone(player, a)) {
                            n++;
                        }
                    }
                    progress(player, quest, n);
                }
                case "has" -> {
                    int total = 0;
                    for (ItemStack stack : items) {
                        if (matches(task.items, stack)) {
                            total += stack.getCount();
                        }
                    }
                    progress(player, quest, task.count <= 1 ? (total > 0 ? 1 : 0) : total);
                }
                case "distinct" -> {
                    Set<String> kinds = new HashSet<>();
                    for (ItemStack stack : items) {
                        if (matches(task.items, stack)) {
                            kinds.add(id(stack));
                        }
                    }
                    progress(player, quest, kinds.size());
                }
                case "all" -> {
                    boolean ok = true;
                    for (String spec : task.items) {
                        boolean found = false;
                        for (ItemStack stack : items) {
                            if (matches(spec, stack)) {
                                found = true;
                                break;
                            }
                        }
                        if (!found) {
                            ok = false;
                            break;
                        }
                    }
                    if (ok) {
                        complete(player, quest);
                    }
                }
                case "wear" -> {
                    if (armorMatching(player, task.items) > 0) {
                        complete(player, quest);
                    }
                }
                case "armor" -> progress(player, quest, armorMatching(player, task.items));
                case "level" -> progress(player, quest, player.experienceLevel);
                case "quests" -> progress(player, quest, doneCount(player));
                case "stat" -> progress(player, quest, statTotal(player, quest));
                case "far" -> {
                    BlockPos spawn = level.getSharedSpawnPos();
                    double d = Math.hypot(player.getX() - spawn.getX(), player.getZ() - spawn.getZ());
                    if (level.dimension() == Level.OVERWORLD) {
                        int best = Math.max(child(root(player), "count").getInt(quest.id), (int) d);
                        progress(player, quest, best);
                    }
                }
                case "biome" -> {
                    Holder<Biome> biome = level.getBiome(player.blockPosition());
                    biome.unwrapKey().ifPresent(key -> {
                        String name = key.location().toString();
                        if (Match.any(task.items, name, rl -> biome.is(TagKey.create(Registries.BIOME, rl)))) {
                            addUnique(player, quest, name);
                        }
                    });
                }
                case "structure" -> structureQuests.add(quest);
                case "near" -> {
                    if (nearby == null) {
                        nearby = level.getEntities(player, player.getBoundingBox().inflate(24), e -> e instanceof LivingEntity);
                    }
                    for (Entity e : nearby) {
                        if (matches(task.items, e)) {
                            addUnique(player, quest, id(e));
                        }
                    }
                }
                case "owned" -> {
                    // evcil ve sahibi bu oyuncu olan canli yakinda olmali (32 blok)
                    if (nearby32 == null) {
                        nearby32 = level.getEntities(player, player.getBoundingBox().inflate(32),
                                e -> e instanceof LivingEntity);
                    }
                    for (Entity e : nearby32) {
                        if (matches(task.items, e) && player.getUUID().equals(ownerOf(e))) {
                            complete(player, quest);
                            break;
                        }
                    }
                }
                case "near_block" -> {
                    if (nearBlock(player, task.items)) {
                        complete(player, quest);
                    }
                }
                case "ride_time" -> {
                    if (riding) {
                        add(player, quest, 1);
                    }
                }
                case "ride_dist" -> {
                    if (blocks > 0) {
                        add(player, quest, blocks);
                    }
                }
                case "dive" -> {
                    if (riding && id(vehicle).equals(task.entity) && vehicle.isUnderWater()) {
                        add(player, quest, 1);
                    }
                }
                case "family" -> {
                    long babies = near.stream().filter(Tracker::isBaby).count();
                    if (babies >= 1 && near.size() - babies >= 2) {
                        complete(player, quest);
                    }
                }
                case "unique_baby" -> {
                    for (Entity dragon : near) {
                        if (isBaby(dragon) && dragon.distanceTo(player) <= 10) {
                            addUnique(player, quest, dragon.getUUID().toString());
                        }
                    }
                }
                case "crowd" -> {
                    if (near.size() > child(root(player), "count").getInt(quest.id)) {
                        progress(player, quest, near.size());
                    }
                }
                case "moon" -> {
                    if (level.dimension() == Level.OVERWORLD && level.isNight()
                            && level.getMoonPhase() == 0 && !near.isEmpty()) {
                        complete(player, quest);
                    }
                }
                default -> {
                }
            }
        }
        if (!structureQuests.isEmpty()) {
            scanStructures(player, structureQuests);
        }
        announce(player);
        if (DIRTY.remove(player.getUUID())) {
            sync(player);
        }
    }

    // ---------------------------------------------------------------- olaylar

    private static void afterEvent(ServerPlayer player) {
        announce(player);
        if (DIRTY.remove(player.getUUID())) {
            sync(player);
        }
    }

    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getHand() != InteractionHand.MAIN_HAND
                || !isDragon(event.getTarget())) {
            return;
        }
        long time = player.level().getGameTime();
        Long last = LAST_TOUCH.get(player.getUUID());
        if (last != null && time >= last && time - last < 20) {
            return;
        }
        LAST_TOUCH.put(player.getUUID(), time);

        boolean food = event.getItemStack().has(DataComponents.FOOD);
        open(player, "touch").forEach(q -> add(player, q, 1));
        open(player, "unique_touch").forEach(q -> addUnique(player, q, event.getTarget().getUUID().toString()));
        if (food) {
            open(player, "feed").forEach(q -> add(player, q, 1));
            if (isBaby(event.getTarget())) {
                open(player, "feed_baby").forEach(q -> complete(player, q));
            }
        }
        afterEvent(player);
    }

    private static void used(Player entity, ItemStack stack) {
        if (entity instanceof ServerPlayer player && !stack.isEmpty()) {
            for (QuestBook.Quest q : open(player, "use")) {
                if (matches(q.task.items, stack)) {
                    add(player, q, 1);
                }
            }
            afterEvent(player);
        }
    }

    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        used(event.getEntity(), event.getItemStack());
    }

    public static void onUseOnBlock(PlayerInteractEvent.RightClickBlock event) {
        used(event.getEntity(), event.getItemStack());
    }

    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            for (QuestBook.Quest q : open(player, "place")) {
                if (matches(q.task.items, event.getPlacedBlock())) {
                    add(player, q, 1);
                }
            }
            afterEvent(player);
        }
    }

    public static void onTame(AnimalTameEvent event) {
        if (event.getTamer() instanceof ServerPlayer player) {
            open(player, "tame").forEach(q -> add(player, q, 1));
            afterEvent(player);
        }
    }

    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Enemy)) {
            return;
        }
        Entity killer = event.getSource().getEntity();
        ServerPlayer rider = null;
        if (killer instanceof ServerPlayer player && isDragon(player.getVehicle())) {
            rider = player;
        } else if (isDragon(killer)) {
            for (Entity passenger : killer.getPassengers()) {
                if (passenger instanceof ServerPlayer player) {
                    rider = player;
                    break;
                }
            }
        }
        if (rider != null) {
            ServerPlayer player = rider;
            open(player, "ride_kill").forEach(q -> add(player, q, 1));
            afterEvent(player);
        }
    }

    public static void onCommand(CommandEvent event) {
        if (!(event.getParseResults().getContext().getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        String text = event.getParseResults().getReader().getString().trim();
        if (text.startsWith("/")) {
            text = text.substring(1);
        }
        String command = text.split(" ")[0].toLowerCase(java.util.Locale.ROOT);
        for (QuestBook.Quest quest : open(player, "command")) {
            if (quest.task.items.stream().noneMatch(command::contains)) {
                continue;
            }
            if (quest.task.near == null
                    || dragonsNear(player, 16).stream().anyMatch(e -> id(e).equals(quest.task.near))) {
                complete(player, quest);
            }
        }
        afterEvent(player);
    }

    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CompoundTag mine = root(player);
            if (!mine.getBoolean("book")) {
                mine.putBoolean("book", true);
                ItemStack book = new ItemStack(RiseOfDragons.QUEST_BOOK.get());
                if (!player.getInventory().add(book)) {
                    player.drop(book, false);
                }
            }
            sync(player);
        }
    }

    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            LAST_POS.remove(player.getUUID());
            sync(player);
        }
    }

    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        DIRTY.remove(id);
        LAST_POS.remove(id);
        DISTANCE_REST.remove(id);
        LAST_TOUCH.remove(id);
        JUST_DONE.remove(id);
    }

    private Tracker() {
    }
}
