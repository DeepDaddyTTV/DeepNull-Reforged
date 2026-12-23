<!-- tag: v4.3.1-fabric-26.1 | date: 2026-12-11 -->

Bug-fix release for Minecraft `26.1` and `26.1.2` on Fabric.

## Fixes

- Fixed hoppers and pipes losing items from a docked Null. A hopper draining a docked Null into a chest delivered only part of it, and the rest disappeared. This affected 4.3.0.
- Fixed typing "e" in the Extract Limit or Stoneworks amount box closing the Null.
- Fixed the Null Workbench refusing to make a DampNull from a Null with an upgrade a DampNull can't hold, such as a Filter Upgrade. The craft now goes ahead, and those upgrades come out of the output slot one at a time after you take the DampNull.
- Fixed Shift + Right-click with a Null on a Refined Storage Grid or Interface briefly showing the Null's block placed in front of it. A Grid or Interface without a working network now does nothing instead of placing the block.
- Fixed the Stoneworks amount box keeping focus after typing. Enter or a click elsewhere now lets go of it.
