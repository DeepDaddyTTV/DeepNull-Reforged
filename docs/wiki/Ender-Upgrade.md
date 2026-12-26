# Ender Upgrade

Puts a DeepNull or DampNull on an Ender channel. A channel is shared storage kept by the world, not by any one Null. Every Null holding a card on the same channel sees and changes the same items, fluids and chemicals, across dimensions.

## Availability

- DeepNull or DampNull
- Every tier

## Linking A Card

1. Dock a Null in a Docking Station.
2. Shift-right-click the Docking Station with an Ender Upgrade.

The docked Null becomes the channel's **original Null**. Its items, fluids and chemicals move onto the channel, and it stays on the channel even after it leaves the Docking Station. If the docked Null is already on a channel, the card joins that channel instead of starting a new one.

A linked card glows like an enchanted item. A card only works in a Null of the same type and tier as the original Null. The tooltip shows the type and tier. With Advanced Tooltips on (F3+H), it also shows the card's channel code, such as `3F2A-91C4`, so you can tell two cards apart.

## Using A Linked Card

- Install the card in another Null's Ender slot. That Null now shows the channel.
- Items already in that Null are added to the channel. Anything that does not fit stays in the Null and comes back when the card is removed.
- While the card is installed, the Null shows only the channel.
- Removing the card leaves the channel's items on the channel, not in the Null. Put the card in any matching Null to reach them again.
- Recipes never use up a linked card, so you can't craft one away by accident. Unlink it first.

## Copying A Card

From 5.0.0: Open the Sync tab of a Null Workbench. Put the linked card in the Null slot and a blank Ender Upgrade in the Synchronizer slot, then press Copy Card. When it finishes, the original card comes back in the left output and a copy on the same channel in the right one, so several Nulls can share one channel. Each copy uses one blank card.

In 4.3.0: Put a linked card and a blank Ender Upgrade, and nothing else, in the Craft grid of a Null Workbench. When the craft finishes, the output is a copy on the same channel. The blank card is used up and the original stays in the grid, so several Nulls can share one channel. Add more blank cards to make more copies.

## Cards And Dock Access (from 5.0.0)

A card works while the player who linked it may use a dock that shows the channel. When that dock's [Dock Access](Null-Controller#dock-access) stops including them, the card and its copies stop working, wherever they are.

- The items stay on the channel. The Null with the card shows only its own contents and says that the Ender Upgrade is off.
- The card works again when the dock is shared with that player again.
- Cards linked by the dock's owner always work, so you can give one to a friend on purpose. To take it back, use Unlink, which clears every card on the channel.
- While the owner carries the original Null, cards keep working as they did. When it is docked again, the new dock's setting counts.
- Cards linked before 5.0.0 don't record who linked them, so they keep working. Unlink clears those too.

## Unlinking

Open the upgrade screen of a Null on the channel, right-click the Ender Upgrade slot, and choose **Unlink**. This works from the original Null too, where the slot may be empty.

- The channel's contents go back to the original Null if it is still docked where the channel started. Otherwise they go into the Null you unlinked from.
- Items that do not fit go to your inventory, or drop at your feet.
- If a fluid or chemical needs a tank that is already in use, Unlink is refused and nothing changes. Empty that tank and try again.
- The channel is deleted. Every card on it, including copies, becomes blank and can be linked again.

## Warning: One Channel Per Card

A card holds one channel at a time. Shift-right-clicking a different docked Null with a linked card moves the card to that Null's channel. If the old channel is empty, it is deleted and its other cards become blank. Otherwise it is only reachable through other cards still on it, or through its original Null.

**If no other card and no original Null still holds the old channel, its contents are lost.** Unlink a channel before reusing its last card.

## Older Worlds

Cards linked before channels existed still point at a Docking Station. The first time one is used, the Null docked there becomes the original Null of a new channel, and every old card for that station joins it.

## Crafting

Recipe viewers such as JEI show this recipe in game too.
