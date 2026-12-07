package net.magister.liberanimalium.fauna.api;

import net.minecraft.world.phys.Vec3;

public record MoveIntent(Vec3 direction, float speed, MoveMode mode, boolean running) {
}
