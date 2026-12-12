package com.sonicether.soundphysics.config;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class SoundTypes {

    private static final Map<ResourceKey<BlockSoundSet>, String> TRANSLATION_MAP;

    static {
        Map<ResourceKey<BlockSoundSet>, String> names = new HashMap<>();

        // 26.4 (Quasar MC port): block sounds are data-driven BlockSoundSet keys; every vanilla set gets its key path in
        // upper case as its config name, which matches the old SoundType field names ("WOOD", "DEEPSLATE_BRICKS", ...)
        for (java.lang.reflect.Field field : BlockSoundSets.class.getFields()) {
            if (!java.lang.reflect.Modifier.isStatic(field.getModifiers()) || field.getType() != ResourceKey.class) {
                continue;
            }
            try {
                @SuppressWarnings("unchecked")
                ResourceKey<BlockSoundSet> key = (ResourceKey<BlockSoundSet>) field.get(null);
                names.put(key, key.identifier().getPath().toUpperCase(Locale.ROOT));
            } catch (IllegalAccessException ignored) {
            }
        }

        TRANSLATION_MAP = Collections.unmodifiableMap(names);
    }

    public static Map<ResourceKey<BlockSoundSet>, String> getTranslationMap() {
        return TRANSLATION_MAP;
    }

    @Nullable
    public static String getName(ResourceKey<BlockSoundSet> soundType) {
        return TRANSLATION_MAP.get(soundType);
    }

    @Nullable
    public static ResourceKey<BlockSoundSet> getSoundType(String name) {
        return TRANSLATION_MAP.entrySet().stream().filter(e -> e.getValue().equals(name)).map(Map.Entry::getKey).findFirst().orElse(null);
    }

    public static MutableComponent getNameComponent(ResourceKey<BlockSoundSet> soundType) {
        String name = getName(soundType);
        if (name == null) {
            return Component.literal("N/A");
        }
        String[] split = name.split("_");
        StringBuilder builder = new StringBuilder();
        for (String s : split) {
            builder.append(s.charAt(0));
            builder.append(s.substring(1).toLowerCase(Locale.ROOT));
            builder.append(" ");
        }

        return Component.literal(builder.toString().trim());
    }

}
