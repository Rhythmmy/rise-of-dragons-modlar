package com.riseofdragons.taming;

import java.util.UUID;

/** DragonBase'e mixin ile eklenen besleme ilerlemesi. */
public interface TamingProgressAccess {
    UUID rod$getGroundMealOwner();

    int rod$getHandFeedCount();

    void rod$setGroundMealOwner(UUID owner);

    void rod$setHandFeedCount(int count);

    void rod$clearTamingProgress();
}
