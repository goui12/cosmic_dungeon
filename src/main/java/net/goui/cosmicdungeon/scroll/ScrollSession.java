package net.goui.cosmicdungeon.scroll;

import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** One pending open per connected player. A copied loot stack can be identical without being the same item. */
record ScrollSession(UUID token, InteractionHand hand, int slot, ItemStack original, ItemStack image,
                     ResourceKey<Level> dimension, long runId, boolean developer) {
    enum Decision { REJECT, KEEP, SAVE, CONSUME }

    boolean disposable() { return !developer && runId > 0; }

    Decision resolve(ScrollPayloads.Finish request, ItemStack held, int currentSlot,
                     ResourceKey<Level> world, long currentRun, boolean editor) {
        if (!token.equals(request.token()) || currentSlot != slot || editor != developer
                || !dimension.equals(world) || currentRun != runId || held != original
                || held.getCount() != 1 || !ItemStack.matches(image, held)) return Decision.REJECT;
        if (request.save()) return developer ? Decision.SAVE : Decision.REJECT;
        return disposable() ? Decision.CONSUME : Decision.KEEP;
    }
}
