package dev.deepdaddyttv.deepnullreforged.fabric.mixin;

import dev.deepdaddyttv.deepnullreforged.compat.GameTestHelperCompat;
import net.minecraft.gametest.framework.GameTestHelper;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(GameTestHelper.class)
abstract class GameTestHelperCompatMixin implements GameTestHelperCompat {
}
