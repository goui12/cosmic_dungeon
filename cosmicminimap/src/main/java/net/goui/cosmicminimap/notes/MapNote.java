package net.goui.cosmicminimap.notes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;

import java.util.Locale;
import java.util.UUID;

/** A note is addressed by its name within one template, including its subdimensions. */
public record MapNote(UUID id, String name, String dimension, BlockPos pos, String text) {
    static final Codec<MapNote> CODEC = RecordCodecBuilder.create(fields -> fields.group(
            Codec.STRING.xmap(UUID::fromString, UUID::toString).fieldOf("id").forGetter(MapNote::id),
            Codec.STRING.fieldOf("name").forGetter(MapNote::name),
            Codec.STRING.fieldOf("dimension").forGetter(MapNote::dimension),
            BlockPos.CODEC.fieldOf("pos").forGetter(MapNote::pos),
            Codec.STRING.fieldOf("text").forGetter(MapNote::text)
    ).apply(fields, MapNote::new));

    public MapNote {
        pos = pos.immutable();
    }

    MapNote(String name, String dimension, BlockPos pos, String text) {
        this(UUID.randomUUID(), name, dimension, pos, text);
    }

    static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
