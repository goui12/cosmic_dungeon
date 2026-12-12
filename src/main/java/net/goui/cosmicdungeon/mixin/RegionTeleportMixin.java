package net.goui.cosmicdungeon.mixin;

import net.goui.cosmicdungeon.region.RegionRecordServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

/** Movement validation corrections go directly to the connection and do not use these gameplay teleports. */
@Mixin(ServerPlayer.class)
public abstract class RegionTeleportMixin {
    @Inject(method={"teleportTo(DDD)V", "teleportRelative(DDD)V"}, at=@At("RETURN"))
    private void cosmicdungeon$direct(double x, double y, double z, CallbackInfo ci) {
        RegionRecordServer.refresh((ServerPlayer)(Object)this);
    }

    @Inject(method="teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;", at=@At("RETURN"))
    private void cosmicdungeon$travel(TeleportTransition transition, CallbackInfoReturnable<ServerPlayer> result) {
        if (result.getReturnValue() != null) RegionRecordServer.refresh(result.getReturnValue());
    }
}
