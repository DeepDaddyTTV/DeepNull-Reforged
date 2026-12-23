<!-- tag: v4.0.16-beta-fabric-1.21.1 | date: 2026-03-27 | early -->

Fabric beta for **Minecraft 1.21.1**.

This is a **beta** build of the Fabric port. It is playable, but it is not final yet. Expect bugs, edge cases, and a few remaining parity gaps while the port continues to be stabilized.

## Highlights

- DeepNull Reforged is available on **Fabric 1.21.1**
- Fabric config files now load through a real Fabric-compatible config backend
- DeepNull and DampNull custom item rendering is restored
- `Shift + Scroll` slot selection works again
- Stored right click item-use behavior works again for supported singleton items inside the DeepNull
- GUI stack counts are formatted correctly again, including values like `1K`
- Creative DeepNull energy display is fixed
- DampNull fluid placement is fixed
- Creative DampNull keeps matching source fluids in the selected tank and voids overflow instead of moving it into another tank
- DeepNull and DampNull GUI titles are restored
- DeepNull auto-pickup now absorbs and voids matching item overflow by default when the matching stored slot is already full
- Added the `voidFullItemsOnPickup` server config option for the new overflow behavior
- Chemical Upgrade now only loads and appears when Mekanism is installed and chemical storage is enabled

## Notes

- Middle click is blocked only inside the DeepNull GUI where custom extraction uses it
- Fabric now generates real `client`, `common`, and `server` config files for DeepNull Reforged
- This build should be considered **test-ready**, not final
- Back up worlds before updating
