/**
 * Slot-based item, fluid and energy handler interfaces for DeepNull's internal storage code.
 *
 * <p>NeoForge 26.3 removed its legacy {@code IItemHandler}, {@code IFluidHandler} and {@code IEnergyStorage}
 * APIs in favour of {@code ResourceHandler} and transactions. DeepNull's storage, menus and tests are built on
 * slot-based handlers, so this package keeps those shapes for internal use. Everything other mods see still goes
 * through the transfer capabilities registered in {@code ModCapabilities}; {@link
 * dev.deepdaddyttv.deepnullreforged.capability.legacy.TransferHandlers} adapts other mods' handlers back to
 * these interfaces where DeepNull code needs them.</p>
 */
package dev.deepdaddyttv.deepnullreforged.capability.legacy;
