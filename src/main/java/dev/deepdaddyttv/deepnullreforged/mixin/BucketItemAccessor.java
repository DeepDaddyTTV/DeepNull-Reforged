package dev.deepdaddyttv.deepnullreforged.mixin;

import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads the fluid a bucket holds (Forge adds BucketItem.getFluid; vanilla keeps it private). */
@Mixin(BucketItem.class)
public interface BucketItemAccessor {
    @Accessor("content")
    Fluid deepnull$getContent();
}
