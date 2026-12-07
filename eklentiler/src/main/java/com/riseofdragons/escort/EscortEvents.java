package com.riseofdragons.escort;

import net.magister.liberanimalium.chassis.FaunaBase;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.UUID;

public final class EscortEvents {
    public static final ResourceLocation WHISTLE = ResourceLocation.fromNamespaceAndPath("bookofdragons", "dragon_whistle");

    /** Rider's Gear gogusluk parcasi (dragonglider:dragon_glider_suit_*) giyili mi. */
    public static boolean wearsRiderSuit(Player player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.isEmpty()) {
            return false;
        }
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(chest.getItem());
        return "dragonglider".equals(key.getNamespace()) && key.getPath().startsWith("dragon_glider_suit");
    }

    /** Book of Dragons ejderhasi mi (FAUNA govdesi + bookofdragons kimligi). */
    public static boolean isBodDragon(Entity entity) {
        return entity instanceof FaunaBase
                && "bookofdragons".equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace());
    }

    /** Oyuncu havada mi (yerde, suda, binekte ya da yaratici ucusta degil). */
    public static boolean airborne(Player player) {
        return !player.onGround() && !player.isInWater() && !player.isInLava() && !player.isPassenger()
                && !player.getAbilities().flying && !player.isSpectator();
    }

    /** Dudugun bagli oldugu ejderhanin kimligi (Book of Dragons: BoundDragonUUID). */
    public static UUID boundDragon(ItemStack whistle) {
        CustomData data = whistle.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return null;
        }
        String raw = data.copyTag().getString("BoundDragonUUID");
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static void onMount(EntityMountEvent event) {
        if (!event.isDismounting() || event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getEntityMounting() instanceof ServerPlayer player)) {
            return;
        }
        Entity mount = event.getEntityBeingMounted();
        if (!isBodDragon(mount) || !(mount instanceof FaunaBase dragon)) {
            return;
        }
        if (!player.getUUID().equals(dragon.getOwnerUUID()) || !wearsRiderSuit(player)) {
            return;
        }
        EscortManager.startEscort(player, dragon);
    }

    /** Havada dudugu calmak: ejderha yakinda ve yukluyse hemen yakalama. Degilse Book of Dragons'un kendi dudugu calisir. */
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!WHISTLE.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()))) {
            return;
        }
        if (player.isShiftKeyDown() || !EscortManager.inTheAir(player)) {
            return;
        }
        UUID dragonId = boundDragon(stack);
        if (dragonId == null || player.getCooldowns().isOnCooldown(stack.getItem())) {
            return;
        }
        if (EscortManager.whistleInTheAir(player, dragonId)) {
            player.getCooldowns().addCooldown(stack.getItem(), 40);
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        EscortManager.tick(event.getServer());
    }

    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        EscortManager.stop(event.getEntity().getUUID());
    }

    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        EscortManager.stop(event.getEntity().getUUID());
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        EscortManager.clear();
    }

    private EscortEvents() {
    }
}
