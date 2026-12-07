package com.riseofdragons.escort;

import net.magister.liberanimalium.chassis.FaunaBase;
import net.magister.liberanimalium.chassis.component.GripComponent;
import net.magister.liberanimalium.fauna.api.MoveIntent;
import net.magister.liberanimalium.fauna.api.MoveMode;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Eslik ve yakalama durumlari. Yalnizca sunucu tarafinda calisir.
 * Ejderhanin yonu, FAUNA'nin hareket istegi (MoveIntent) degistirilerek verilir; bkz. FaunaBaseMixin.
 *
 * Yakalama uc asamali: CATCH (ejderha oyuncunun altina dalar, yaklastikca hizini oyuncuya esitler),
 * LIFT (oyuncu birkac tik icinde yumusakca eyere cekilir), sonra oyuncu ejderhaya biner.
 */
public final class EscortManager {
    /** Yakalama icin ejderhanin en fazla uzakligi (blok). */
    static final double CATCH_RANGE = 160.0;
    /** Eslikte ejderha bu kadar uzaklasirsa eslik biter. */
    static final double ESCORT_LOST = 128.0;
    /** Eslikte ejderhanin yandan mesafesi (3. sahis kamerada gorunsun diye yakin). */
    static final double ESCORT_SIDE = 3.5;
    /** Eslikte ejderhanin oyuncuya gore yuksekligi. */
    static final double ESCORT_HEIGHT = 1.0;
    /** Eslikte ejderha yerden en az bu kadar yukarida durur. */
    static final double GROUND_CLEARANCE = 4.0;
    /** Yakalama icin en fazla sure (tik). */
    static final int CATCH_TIMEOUT = 300;
    /** Dudukten sonra ejderhanin ortaya cikmasini bekleme suresi (tik). */
    static final int PENDING_TIMEOUT = 400;
    /** Yakalama sirasinda oyuncunun en hizli dusus hizi. */
    static final double SLOW_FALL = -0.55;
    /** Bu mesafeye gelince oyuncu eyere cekilmeye baslar. */
    static final double LIFT_START = 2.8;
    /** Eyere cekme en fazla bu kadar tik surer. */
    static final int LIFT_TICKS = 12;
    /** Ejderhanin yakalamaya giderken en yuksek ek hizi (blok/tik). */
    static final double CATCH_MAX_SPEED = 1.6;

    enum Mode { ESCORT, CATCH, LIFT }

    static final class Session {
        final UUID dragon;
        Mode mode;
        int age;
        int liftAge;
        boolean announced;
        int reachTries;
        /** +1 sag, -1 sol. */
        int side = 1;
        int sideCheck;
        Vec3 heading;
        float speed = 0.8F;

        Session(UUID dragon, Mode mode) {
            this.dragon = dragon;
            this.mode = mode;
        }
    }

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final Map<UUID, UUID> PENDING = new HashMap<>();
    private static final Map<UUID, Integer> PENDING_AGE = new HashMap<>();
    /** Ejderha kimligi -> FAUNA'ya verilecek yon. */
    private static final Map<UUID, Vec3> HEADINGS = new HashMap<>();
    private static final Map<UUID, Float> SPEEDS = new HashMap<>();
    private static final Map<UUID, Boolean> RUNNING = new HashMap<>();

    /** Mixin buradan sorar: bu ejderhayi biz mi yonetiyoruz. */
    public static MoveIntent override(Entity entity, MoveIntent original) {
        if (entity.level().isClientSide()) {
            return original;
        }
        Vec3 dir = HEADINGS.get(entity.getUUID());
        if (dir == null) {
            return original;
        }
        return new MoveIntent(dir, SPEEDS.getOrDefault(entity.getUUID(), 1.0F), MoveMode.AIR,
                RUNNING.getOrDefault(entity.getUUID(), Boolean.TRUE));
    }

    public static boolean inTheAir(ServerPlayer player) {
        if (!EscortEvents.airborne(player)) {
            return false;
        }
        Session s = SESSIONS.get(player.getUUID());
        // Ejderhadan atladiysa ya da gercekten dusuyor/suzuluyorsa (kucuk ziplamalar sayilmaz).
        return (s != null && s.mode == Mode.ESCORT) || player.fallDistance > 1.0F
                || player.getDeltaMovement().y < -0.1;
    }

    static void startEscort(ServerPlayer player, FaunaBase dragon) {
        Session old = SESSIONS.remove(player.getUUID());
        if (old != null) {
            release(old.dragon);
        }
        Session s = new Session(dragon.getUUID(), Mode.ESCORT);
        s.side = openSide(player);
        SESSIONS.put(player.getUUID(), s);
    }

    /** true donerse duduk olayini biz kullandik (Book of Dragons'un kendi cagirmasi calismaz). */
    public static boolean whistleInTheAir(ServerPlayer player, UUID dragonId) {
        ServerLevel level = player.serverLevel();
        Entity entity = level.getEntity(dragonId);
        if (!(entity instanceof FaunaBase dragon) || !dragon.isAlive()) {
            // Ejderha dunyada degil (duduge saklanmis ya da uzakta yuklu degil): Book of Dragons kendi isini yapsin,
            // ejderha ortaya cikinca biz yakalariz.
            PENDING.put(player.getUUID(), dragonId);
            PENDING_AGE.put(player.getUUID(), 0);
            return false;
        }
        if (!player.getUUID().equals(dragon.getOwnerUUID())) {
            return false;
        }
        if (dragon.isVehicle()) {
            say(player, "riseofdragons_eklentiler.catch.busy", dragon);
            return true;
        }
        if (dragon.distanceTo(player) > CATCH_RANGE) {
            PENDING.put(player.getUUID(), dragonId);
            PENDING_AGE.put(player.getUUID(), 0);
            return false;
        }
        startCatch(player, dragon);
        return true;
    }

    private static void startCatch(ServerPlayer player, FaunaBase dragon) {
        Session old = SESSIONS.get(player.getUUID());
        if (old != null && !old.dragon.equals(dragon.getUUID())) {
            release(old.dragon);
        }
        Session s = new Session(dragon.getUUID(), Mode.CATCH);
        if (old != null && old.dragon.equals(dragon.getUUID())) {
            s.heading = old.heading;
            s.side = old.side;
        }
        SESSIONS.put(player.getUUID(), s);
        PENDING.remove(player.getUUID());
        PENDING_AGE.remove(player.getUUID());
        dragon.setOrderedToSit(false);
        dragon.setInSittingPose(false);
        playWhistle(player);
        say(player, "riseofdragons_eklentiler.catch.start", dragon);
    }

    static void tick(MinecraftServer server) {
        if (SESSIONS.isEmpty() && PENDING.isEmpty()) {
            return;
        }
        tickPending(server);
        Iterator<Map.Entry<UUID, Session>> it = SESSIONS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Session> e = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(e.getKey());
            Session s = e.getValue();
            boolean keep = player != null && step(player, s);
            if (!keep) {
                release(s.dragon);
                it.remove();
            }
        }
    }

    private static void tickPending(MinecraftServer server) {
        Iterator<Map.Entry<UUID, UUID>> it = PENDING.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, UUID> e = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(e.getKey());
            int age = PENDING_AGE.merge(e.getKey(), 1, Integer::sum);
            if (player == null || age > PENDING_TIMEOUT || !EscortEvents.airborne(player)) {
                PENDING_AGE.remove(e.getKey());
                it.remove();
                continue;
            }
            Entity entity = player.serverLevel().getEntity(e.getValue());
            if (entity instanceof FaunaBase dragon && dragon.isAlive() && !dragon.isVehicle()
                    && player.getUUID().equals(dragon.getOwnerUUID()) && dragon.distanceTo(player) <= CATCH_RANGE) {
                PENDING_AGE.remove(e.getKey());
                it.remove();
                Session s = new Session(dragon.getUUID(), Mode.CATCH);
                Session old = SESSIONS.put(player.getUUID(), s);
                if (old != null && !old.dragon.equals(s.dragon)) {
                    release(old.dragon);
                }
                dragon.setOrderedToSit(false);
                dragon.setInSittingPose(false);
                say(player, "riseofdragons_eklentiler.catch.start", dragon);
            }
        }
    }

    /** false donerse oturum biter. */
    private static boolean step(ServerPlayer player, Session s) {
        s.age++;
        Entity entity = player.serverLevel().getEntity(s.dragon);
        if (!(entity instanceof FaunaBase dragon) || !dragon.isAlive() || player.isSpectator()) {
            return false;
        }
        double dist = dragon.distanceTo(player);
        boolean inAir = EscortEvents.airborne(player);

        if (s.mode == Mode.ESCORT) {
            if (!inAir) {
                // Ejderhadan yere indiyse ya da hic havalanmadiysa eslik biter.
                return s.age < 40 && !player.onGround();
            }
            if (dist > ESCORT_LOST) {
                return false;
            }
            if (!s.announced && s.age > 6) {
                s.announced = true;
                say(player, "riseofdragons_eklentiler.escort.start", dragon);
            }
            escortStep(player, dragon, s);
            return true;
        }

        if (!inAir) {
            return false;
        }

        if (s.mode == Mode.LIFT) {
            return liftStep(player, dragon, s);
        }

        // Yakalama: ejderha dalar.
        if (s.age > CATCH_TIMEOUT) {
            say(player, "riseofdragons_eklentiler.catch.missed", dragon);
            return false;
        }
        if (dist <= LIFT_START) {
            s.mode = Mode.LIFT;
            s.liftAge = 0;
            return liftStep(player, dragon, s);
        }
        catchStep(player, dragon, dist, s);
        return true;
    }

    /** Ejderha oyuncunun yaninda, biraz yukarisinda ucar; yumusak doner, araziye gore yukselir. */
    private static void escortStep(ServerPlayer player, FaunaBase dragon, Session s) {
        Vec3 vel = player.getDeltaMovement();
        Vec3 flat = new Vec3(vel.x, 0, vel.z);
        if (flat.lengthSqr() < 1.0E-3) {
            flat = Vec3.directionFromRotation(0, player.getYRot());
        }
        flat = flat.normalize();

        // Tarafi ara ara yeniden degerlendir: hangi taraf daha acik.
        if (++s.sideCheck >= 40) {
            s.sideCheck = 0;
            int better = openSide(player);
            if (better != s.side && sideGap(player, better) > 4) {
                s.side = better;
            }
        }

        Vec3 right = new Vec3(-flat.z, 0, flat.x);
        Vec3 target = player.position().add(right.scale(ESCORT_SIDE * s.side)).add(0, ESCORT_HEIGHT, 0)
                .add(vel.scale(4));
        target = aboveTerrain(player.level(), target, flat);

        Vec3 toTarget = target.subtract(dragon.position());
        double d = toTarget.length();
        Vec3 desired = d < 1.5 ? flat : toTarget.normalize();
        Vec3 heading = smooth(s, desired, 0.25);
        float wantSpeed = (float) Mth.clamp(d / 6.0, 0.55, 1.0);
        s.speed += (wantSpeed - s.speed) * 0.2F;
        steer(dragon, heading, s.speed, d > 8);
        if (d > 10) {
            // Geride kalirsa yetismesine yumusakca yardim et.
            dragon.move(MoverType.SELF, toTarget.normalize().scale(Math.min((d - 8) * 0.15, 1.2)));
        }
    }

    /** Ejderha oyuncunun dusus yolunun altina dalar; yaklastikca hizini oyuncuya esitler. */
    private static void catchStep(ServerPlayer player, FaunaBase dragon, double dist, Session s) {
        Vec3 vel = player.getDeltaMovement();
        double lead = Math.min(6.0, dist / 4.0);
        Vec3 meet = player.position().add(vel.scale(lead)).add(0, -2.2, 0);
        Vec3 toMeet = meet.subtract(dragon.position());
        double d = toMeet.length();
        if (d > 0.01) {
            Vec3 heading = smooth(s, toMeet.normalize(), dist < 12 ? 0.5 : 0.3);
            steer(dragon, heading, 1.0F, dist > 10);
            double playerSpeed = vel.length();
            double speed;
            if (dist > 16) {
                speed = Math.min(CATCH_MAX_SPEED, 0.6 + s.age * 0.03);
            } else {
                // Yakindayken oyuncunun hizindan biraz hizli: gozle gorulur bir yaklasma.
                speed = Math.min(d * 0.35, playerSpeed + 0.35);
            }
            dragon.move(MoverType.SELF, heading.scale(Math.min(d, speed)));
            dragon.fallDistance = 0;
        }
        if (vel.y < SLOW_FALL) {
            player.setDeltaMovement(vel.x, SLOW_FALL, vel.z);
            player.hurtMarked = true;
        }
    }

    /** Oyuncu birkac tik icinde eyere dogru cekilir; ejderha oyuncunun altinda onunla birlikte suzulur. */
    private static boolean liftStep(ServerPlayer player, FaunaBase dragon, Session s) {
        s.liftAge++;
        player.fallDistance = 0;
        Vec3 seat = dragon.getPassengerRidingPosition(player);
        Vec3 toSeat = seat.subtract(player.position());
        if (toSeat.length() < 0.9 || s.liftAge >= LIFT_TICKS) {
            if (catchNow(player, dragon)) {
                say(player, "riseofdragons_eklentiler.catch.done", dragon);
                return false;
            }
            if (++s.reachTries > 20) {
                say(player, "riseofdragons_eklentiler.catch.missed", dragon);
                return false;
            }
        }
        if (toSeat.length() > LIFT_START * 2.5) {
            // Arada acildilarsa tekrar dalis.
            s.mode = Mode.CATCH;
            return true;
        }
        Vec3 pv = player.getDeltaMovement();
        Vec3 glide = new Vec3(pv.x, 0, pv.z);
        // Ejderha oyuncunun yatay hizinda, onun altinda kalir.
        Vec3 under = player.position().add(glide.scale(2)).add(0, -2.0, 0).subtract(dragon.position());
        if (under.lengthSqr() > 1.0E-4) {
            steer(dragon, smooth(s, under.normalize(), 0.5), 0.7F, false);
            dragon.move(MoverType.SELF, under.scale(0.35));
        }
        dragon.fallDistance = 0;
        // Oyuncu eyere dogru yumusakca cekilir.
        Vec3 pull = toSeat.scale(0.35).add(dragon.getDeltaMovement());
        player.setDeltaMovement(pull);
        player.hurtMarked = true;
        return true;
    }

    private static boolean catchNow(ServerPlayer player, FaunaBase dragon) {
        player.fallDistance = 0;
        if (player.startRiding(dragon, true)) {
            return true;
        }
        GripComponent grip = dragon.grip();
        return grip != null && grip.takeNow(player);
    }

    /** Hedef noktayi yerin ve onundeki arazinin yeterince ustune kaldirir. */
    private static Vec3 aboveTerrain(Level level, Vec3 target, Vec3 flat) {
        int here = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(target.x), Mth.floor(target.z));
        Vec3 ahead = target.add(flat.scale(8));
        int front = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(ahead.x), Mth.floor(ahead.z));
        double minY = Math.max(here, front) + GROUND_CLEARANCE;
        return target.y < minY ? new Vec3(target.x, minY, target.z) : target;
    }

    /** Hangi taraf daha acik (arazi daha alcak): +1 sag, -1 sol. */
    private static int openSide(ServerPlayer player) {
        return sideHeight(player, 1) <= sideHeight(player, -1) ? 1 : -1;
    }

    private static int sideGap(ServerPlayer player, int better) {
        return sideHeight(player, -better) - sideHeight(player, better);
    }

    private static int sideHeight(ServerPlayer player, int side) {
        Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 right = new Vec3(-look.z, 0, look.x);
        Vec3 p = player.position().add(right.scale(ESCORT_SIDE * 2 * side));
        return player.level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(p.x), Mth.floor(p.z));
    }

    /** Yon degisimini yumusatir; FAUNA donuslerde ejderhayi kendisi yatirir. */
    private static Vec3 smooth(Session s, Vec3 desired, double rate) {
        if (s.heading == null) {
            s.heading = desired;
            return desired;
        }
        Vec3 h = s.heading.scale(1.0 - rate).add(desired.scale(rate));
        if (h.lengthSqr() < 1.0E-6) {
            h = desired;
        }
        s.heading = h.normalize();
        return s.heading;
    }

    private static void steer(FaunaBase dragon, Vec3 heading, float speed, boolean running) {
        UUID id = dragon.getUUID();
        HEADINGS.put(id, heading);
        SPEEDS.put(id, speed);
        RUNNING.put(id, running);
        dragon.applyMove(new MoveIntent(heading, speed, MoveMode.AIR, running));
    }

    private static void release(UUID dragon) {
        HEADINGS.remove(dragon);
        SPEEDS.remove(dragon);
        RUNNING.remove(dragon);
    }

    static void stop(UUID player) {
        Session s = SESSIONS.remove(player);
        if (s != null) {
            release(s.dragon);
        }
        PENDING.remove(player);
        PENDING_AGE.remove(player);
    }

    static void clear() {
        SESSIONS.clear();
        PENDING.clear();
        PENDING_AGE.clear();
        HEADINGS.clear();
        SPEEDS.clear();
        RUNNING.clear();
    }

    private static void say(ServerPlayer player, String key, Entity dragon) {
        player.displayClientMessage(Component.translatable(key, dragon.getDisplayName()), true);
    }

    private static void playWhistle(ServerPlayer player) {
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.get(EscortEvents.WHISTLE);
        if (sound != null) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS,
                    1.0F, 1.0F);
        }
    }

    private EscortManager() {
    }
}
