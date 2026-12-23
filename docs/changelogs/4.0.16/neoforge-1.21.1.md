<!-- tag: v4.0.16 | date: 2026-03-27 -->

### Fixed
- Restored the original DeepNull auto-pickup overflow behavior for items already stored in a full matching slot.
- Matching items can once again continue to be absorbed and voided instead of being rejected when the matching stored capacity is full.

### Config
- Added `voidFullItemsOnPickup` as a new server config option.
- This defaults to `true` so current behavior matches legacy DeepNull expectations.
- Set it to `false` if you want full matching slots to reject additional picked-up items instead of voiding them.

### Documentation
- Updated the in-game GuideME config reference.
- Updated the repo wiki mirror config reference.
