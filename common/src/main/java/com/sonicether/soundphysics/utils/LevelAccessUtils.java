package com.sonicether.soundphysics.utils;

import com.sonicether.soundphysics.Loggers;
import com.sonicether.soundphysics.SoundPhysicsMod;
import com.sonicether.soundphysics.profiling.TaskProfiler;
import com.sonicether.soundphysics.world.CachingClientLevel;
import com.sonicether.soundphysics.world.ClientLevelProxy;
import com.sonicether.soundphysics.world.ClonedClientLevel;
import com.sonicether.soundphysics.world.UnsafeClientLevel;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;

import javax.annotation.Nullable;

/**
 * Utility module to manage creation, invalidation, and updating of client level clones.
 * <p>
 * Level clones are created on a client tick basis and retained for some time.
 * Any module on any thread may access the cached level clone for read-only world operations.
 *
 * @author Saint (@augustsaintfreytag)
 */
public class LevelAccessUtils {

    private static final TaskProfiler PROFILER = new TaskProfiler("Level Caching");
    private static final Minecraft MC = Minecraft.getInstance();

    // QUASAR: last clone made for the level the player is actually in. Immersive Portals briefly
    // swaps Minecraft#level to other dimensions' levels (portal views, remote chunk packets);
    // those levels never get a clone, so sounds played during a swap found none.
    @Nullable
    private static volatile ClonedClientLevel lastPlayerLevelClone;
    private static volatile long lastMissingCloneWarning;

    // Cache Write

    public static void onLoadLevel(ClientLevel clientLevel) {
        Loggers.logDebug("Creating initial level cache");
        updateLevelCache(clientLevel, levelOriginFromPlayer(), clientLevel.getGameTime());

        SoundRateManager.onLoadLevel(clientLevel);
    }

    public static void onUnloadLevel(ClientLevel clientLevel) {
        lastPlayerLevelClone = null; // QUASAR
        Loggers.logDebug("Removing level cache due to level unload");
        ((CachingClientLevel) clientLevel).sound_physics_remastered$setCachedClone(null);

        SoundRateManager.onUnloadLevel(clientLevel);
    }

    public static void tickLevelCache(ClientLevel clientLevel) {
        if (!SoundPhysicsMod.CONFIG.enabled.get()) {
            return;
        }
        if (SoundPhysicsMod.CONFIG.unsafeLevelAccess.get()) {
            // Disable all level cloning, use direct unsafe main thread access (original behavior).
            return;
        }

        var currentTick = clientLevel.getGameTime();
        var origin = levelOriginFromPlayer();

        // Cast client level reference to interface to access injected level cache property.
        var cachingClientLevel = (CachingClientLevel) clientLevel;
        var clientLevelClone = cachingClientLevel.sound_physics_remastered$getCachedClone();

        if (clientLevelClone == null) {
            // No cache exists, cache first level clone.

            Loggers.logDebug("Creating new level cache, no existing level clone found in client cache.");
            updateLevelCache(clientLevel, origin, SoundPhysicsMod.CONFIG.levelCloneMaxRetainTicks.get());
            return;
        }

        var ticksSinceLastClone = currentTick - clientLevelClone.getTick();
        var distanceSinceLastClone = origin.distSqr(clientLevelClone.getOrigin());

        if (ticksSinceLastClone >= SoundPhysicsMod.CONFIG.levelCloneMaxRetainTicks.get() || distanceSinceLastClone >= SoundPhysicsMod.CONFIG.levelCloneMaxRetainBlockDistance.get()) {
            // Cache expired or player travelled too far from last clone origin point, update cache.

            Loggers.logDebug(
                    "Updating level cache, cache expired ({}/{} ticks) or player moved too far ({}/{} block(s)) from last clone origin.",
                    ticksSinceLastClone, SoundPhysicsMod.CONFIG.levelCloneMaxRetainTicks.get(), distanceSinceLastClone, SoundPhysicsMod.CONFIG.levelCloneMaxRetainBlockDistance.get()
            );

            updateLevelCache(clientLevel, origin, currentTick);
        }
    }

    private static void updateLevelCache(ClientLevel clientLevel, BlockPos origin, long tick) {
        Loggers.logDebug("Updating level cache, creating new level clone with origin {} on tick {}.", origin.toShortString(), tick);

        var profile = PROFILER.profile();
        var cachingClientLevel = (CachingClientLevel) clientLevel;
        var clientLevelClone = new ClonedClientLevel(clientLevel, origin, tick, SoundPhysicsMod.CONFIG.levelCloneRange.get());

        cachingClientLevel.sound_physics_remastered$setCachedClone(clientLevelClone);
        if (MC.player != null && MC.player.level() == clientLevel) {
            lastPlayerLevelClone = clientLevelClone; // QUASAR: fallback for level swaps
        }

        profile.finish();

        Loggers.logProfiling("Updated client level clone in cache in {} ms", profile.getDuration());
        PROFILER.onTally(PROFILER::logResults);
    }

    // Cache Read

    @Nullable
    public static ClientLevelProxy getClientLevelProxy(Minecraft client) {
        var clientLevel = client.level;

        if (clientLevel == null) {
            Loggers.warn("Can not return client level proxy, client level does not exist.");
            return null;
        }

        if (SoundPhysicsMod.CONFIG.unsafeLevelAccess.get()) {
            return new UnsafeClientLevel(clientLevel);
        }

        var cachingClientLevel = (CachingClientLevel) clientLevel;
        var clientLevelClone = cachingClientLevel.sound_physics_remastered$getCachedClone();

        if (clientLevelClone == null) {
            // QUASAR: Minecraft#level may point at another dimension's level for a moment
            // (Immersive Portals). Use the clone of the level the player is really in.
            clientLevelClone = playerLevelClone(client, clientLevel);
        }

        if (clientLevelClone == null) {
            // QUASAR: was logged for every sound; now at most once every 10 seconds.
            long now = System.currentTimeMillis();
            if (now - lastMissingCloneWarning > 10_000L) {
                lastMissingCloneWarning = now;
                Loggers.warn("Can not return client level proxy, client level clone has not been cached. This might only occur once on load.");
            }
            return null;
        }

        return clientLevelClone;
    }

    // QUASAR: clone of the player's own level, or the last one made for it.
    @Nullable
    private static ClonedClientLevel playerLevelClone(Minecraft client, ClientLevel currentLevel) {
        var player = client.player;
        if (player != null && player.level() instanceof ClientLevel playerLevel && playerLevel != currentLevel) {
            var clone = ((CachingClientLevel) playerLevel).sound_physics_remastered$getCachedClone();
            if (clone != null) {
                return clone;
            }
        }
        return lastPlayerLevelClone;
    }

    // Utilities

    private static BlockPos levelOriginFromPlayer() {
        var playerPos = MC.player.position();
        return BlockPos.containing(playerPos);
    }
}
