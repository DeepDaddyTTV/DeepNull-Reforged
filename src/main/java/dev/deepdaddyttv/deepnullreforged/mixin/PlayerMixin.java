package dev.deepdaddyttv.deepnullreforged.mixin;

import dev.deepdaddyttv.deepnullreforged.platform.PersistentData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerMixin implements PersistentData.Holder {
    @Unique
    private static final String DEEPNULL_DATA = "DeepNullReforgedData";
    @Unique
    private CompoundTag deepnull$data = new CompoundTag();

    @Override
    public CompoundTag deepnull$getPersistentData() {
        return deepnull$data;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void deepnull$save(CompoundTag tag, CallbackInfo ci) {
        if (!deepnull$data.isEmpty()) tag.put(DEEPNULL_DATA, deepnull$data);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void deepnull$load(CompoundTag tag, CallbackInfo ci) {
        deepnull$data = tag.getCompound(DEEPNULL_DATA);
    }
}
