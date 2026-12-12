package net.goui.cosmicdungeon.crafting;

import java.util.Set;
import net.goui.cosmicdungeon.potion.ModPotions;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ThrowableHarmTest {
    @Test void separateHarmHasMatchingRoutesAndDoubleDirectPotency() {
        var catalog = PotionRecipeCatalog.classRecipes(FeatureFlags.VANILLA_SET);
        var direct = catalog.target(ModPotions.THROWABLE_HARM_ID);
        var splash = catalog.target("minecraft:harming_splash");
        assertNotEquals(direct, splash);
        assertEquals(Items.SPLASH_POTION,direct.container());
        assertEquals(Set.of("venefex"),direct.classes());
        assertEquals(catalog.routes(splash).stream().map(r -> new PotionRecipeCatalog.Route(
                direct, r.inputPotion(), r.inputContainer(), r.ingredients())).toList(),catalog.routes(direct));
        var effect = direct.potion().value().getEffects().getFirst();
        var ordinary = splash.potion().value().getEffects().getFirst();
        assertEquals(ordinary.getEffect(),effect.getEffect());
        assertEquals(ordinary.getAmplifier()+1,effect.getAmplifier());
    }
}
