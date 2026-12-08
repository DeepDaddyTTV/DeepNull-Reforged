# Fabric 1.21.1 issue review

Reviewed the open DeepDaddyTTV/DeepNull-Reforged issues on 2026-11-17.
This work uses the existing fabric-1.21.1 checkout. No release or issue updates are part of this pass.

## Implemented

- #23: Removed GUI-only global mouse key mappings. Screen handlers retain left/right/middle actions. The client smoke test checks both the mapping list and button helpers.
- #24: Bucket lookup now returns source fluids. Saved flowing-fluid tank entries normalize on load without changing amounts. GameTests exercise 17 world water pickups, sponge pickup, lava bucket identity, and legacy tank migration.
- #22: DeepNull storage-slot THROW handling is bounded before vanilla's bulk throw loop. Q removes one item; Ctrl+Q removes at most one normal stack while preserving extraction restrictions. A GameTest starts with 500,000 clay blocks.
- #14-related hardening: Fabric storage transfers now preview and commit only whole millibuckets. Previously a sub-millibucket drain could commit and then report zero, destroying fluid. The adapter also refuses component-bearing variants it cannot faithfully represent. A GameTest verifies fractional remainder conservation in both directions. This does not establish the cause of the named EvilCraft/EnderIO report.

## Other reports

- #25: Not reproduced on Fabric. A block-destruction GameTest checks that exactly one attached Null drops with its 500,000 stored clay blocks intact. The ATM 11 report does not specify this platform; modpack mining hooks are not covered by this test.
- #19: Storage serialization already saves a count-one item plus a separate integer count. Reloading dropped dock contents passes. A real server restart with the reporter's save, upgrades and mod list has not been reproduced.
- #15: Compression routing was inspected; reproducing the report requires its item recipes, filters, extraction settings and upgrade configuration. No compression behavior change is claimed.
- #18: A request for a broad JEI opt-out. The existing Crafting Tweaks return toggle is narrower; this feature request remains outstanding.
- #12: The reported failing API is from NeoForge 26.1. Fabric's reflective integration also warrants optional-mod testing, but the reported Crafting Tweaks build was not reproduced here.
- #11: Reported against ATM 11. Fabric has its own server lifecycle bridge and linked-dock resolution; no matching Fabric reproduction is established.
- #17, #16, #7: Explicitly target 26.1/26.1.2 or Fabric 26.1 and are outside this platform pass.
- #5: Docked clay-generation feature request from ATM 11; no change in this pass.

## Validation

Use ARM Java 21 on Apple Silicon. The existing Intel Java binary cannot run on this host.
Run build and launch tasks separately: combining clean and runGameTestServer caused Loom's generated argument file to be deleted before launch.

Commands:

```sh
./gradlew build --stacktrace
./gradlew runGameTestServer --no-configuration-cache --stacktrace
DEEPNULL_CI_SMOKE_SERVER=1 ./gradlew runServer --no-configuration-cache --stacktrace --args='nogui'
DEEPNULL_CI_SMOKE_CLIENT=1 ./gradlew runClient --no-configuration-cache --stacktrace
```

These are the local equivalents of the four existing CI jobs. Remote GitHub Actions,
optional-mod combinations, and a packaged-jar installation are separate checks and
must not be inferred from development launches.

Final results: build and all 16 JVM tests passed; all 44 required GameTests passed;
dedicated server reached its started state; client reached TitleScreen and passed
the GUI mouse-binding assertions. No final check failed. Remote Actions,
EvilCraft/EnderIO/ATM 11 combinations, and packaged-jar installation were not run.
The earlier combined clean/launch command failed before game startup; the separate
launch commands above resolved it.

Changed implementation and test files:

- src/main/java/dev/deepdaddyttv/deepnullreforged/client/ClientModEvents.java
- src/main/java/dev/deepdaddyttv/deepnullreforged/fabric/client/DeepNullCiSmokeClient.java
- src/main/java/dev/deepdaddyttv/deepnullreforged/gametest/DeepNullRegressionGameTests.java
- src/main/java/dev/deepdaddyttv/deepnullreforged/menu/DeepNullMenu.java
- src/main/java/dev/deepdaddyttv/deepnullreforged/registry/ModCapabilities.java
- src/main/java/net/neoforged/neoforge/fluids/FluidStack.java
- src/main/java/net/neoforged/neoforge/fluids/FluidUtil.java
