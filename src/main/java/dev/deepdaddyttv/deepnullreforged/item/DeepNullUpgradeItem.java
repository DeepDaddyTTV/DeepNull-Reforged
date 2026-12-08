package dev.deepdaddyttv.deepnullreforged.item;

import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

public class DeepNullUpgradeItem extends Item {
    private final String upgradeId;

    public DeepNullUpgradeItem(String upgradeId, Properties properties) {
        super(properties);
        this.upgradeId = upgradeId;
    }

    public String getUpgradeId() {
        return upgradeId;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(new TranslatableComponent("upgrade." + upgradeId + ".desc"));
    }
}
