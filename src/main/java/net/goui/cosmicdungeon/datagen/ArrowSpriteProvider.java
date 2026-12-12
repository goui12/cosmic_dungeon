package net.goui.cosmicdungeon.datagen;

import com.google.common.hash.Hashing;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.concurrent.CompletableFuture;

/** Pack the original 36x36 artwork for four mip levels without resampling or trimming any source texel. */
public record ArrowSpriteProvider(PackOutput output) implements DataProvider {
    @Override public String getName() { return "High Velocity Arrow atlas sprite"; }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        try (var source = ArrowSpriteProvider.class.getResourceAsStream("/assets/cosmicdungeon/artwork/high_velocity_arrow.png")) {
            if (source == null) throw new IOException("Missing High Velocity Arrow source");
            var art = ImageIO.read(source);
            var sprite = new BufferedImage(art.getWidth()*4, art.getHeight()*4, BufferedImage.TYPE_INT_ARGB);
            for (int y=0; y<sprite.getHeight(); y++)
                for (int x=0; x<sprite.getWidth(); x++) sprite.setRGB(x, y, art.getRGB(x/4, y/4));
            var buffer = new ByteArrayOutputStream();
            if (!ImageIO.write(sprite, "PNG", buffer)) throw new IOException("PNG encoder unavailable");
            var png = buffer.toByteArray();
            cache.writeIfNeeded(output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
                    .resolve("cosmicdungeon/textures/item/high_velocity_arrow.png"), png, Hashing.sha1().hashBytes(png));
            return CompletableFuture.completedFuture(null);
        } catch (IOException e) { return CompletableFuture.failedFuture(e); }
    }
}
