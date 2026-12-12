package com.sonicether.soundphysics.config.blocksound;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;

import com.sonicether.soundphysics.config.SoundTypes;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.Objects;

public class BlockSoundTypeDefinition extends BlockDefinition {

    private final ResourceKey<BlockSoundSet> soundType;

    public BlockSoundTypeDefinition(ResourceKey<BlockSoundSet> soundType) {
        this.soundType = soundType;
    }

    @Override
    public String getConfigString() {
        return SoundTypes.getName(soundType);
    }

    @Override
    @Nullable
    public String getConfigComment() {
        return getName().getString();
    }

    @Override
    public Component getName() {
        return SoundTypes.getNameComponent(soundType).append(Component.literal(" (Sound Type)"));
    }

    public ResourceKey<BlockSoundSet> getSoundType() {
        return soundType;
    }

    @Nullable
    public static BlockSoundTypeDefinition fromConfigString(String configString) {
        ResourceKey<BlockSoundSet> soundType = SoundTypes.getSoundType(configString);
        if (soundType == null) {
            return null;
        }
        return new BlockSoundTypeDefinition(soundType);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        BlockSoundTypeDefinition that = (BlockSoundTypeDefinition) o;
        return Objects.equals(soundType, that.soundType);
    }

    @Override
    public int hashCode() {
        return soundType != null ? soundType.hashCode() : 0;
    }
}
