package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.client.theme.NullTheme;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;
import net.minecraft.client.renderer.Rect2i;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NullControlsTest {
    @Test
    void railPositionRoundTripsThroughItsConfigName() {
        for (NullShortcutController.Anchor anchor : NullShortcutController.Anchor.values()) {
            assertEquals(anchor, NullShortcutController.Anchor.fromConfig(anchor.configName()));
        }
        assertEquals(NullShortcutController.DEFAULT_ANCHOR, NullShortcutController.Anchor.fromConfig("sideways"));
    }

    @Test
    void scaleThreeLayoutLeavesRoomForTitleAndStorageGrid() {
        var rail = NullShortcutController.railArea(NullShortcutController.Anchor.TOP, 69, 5, 202, 246, 5, 8);
        assertTrue(rail.getX() >= 69 + 80);
        assertTrue(rail.getY() + rail.getHeight() <= 5 + 19);
        var panel = InfoPanelScroll.bounds(341, 69, 202, 9, 146, 170, 13);
        assertTrue(panel.getX() >= 0);
        assertTrue(panel.getX() + panel.getWidth() <= 69);
        assertTrue(panel.getWidth() >= 50);
    }

    @Test
    void headerRailLeavesAGapAfterTheTitleForBothNullFamilies() {
        int titleX = 7;
        for (int count : new int[]{4, 5}) {
            for (int width : new int[]{176, 202}) {
                int left = 69;
                int top = 5;
                var rail = NullShortcutController.railArea(NullShortcutController.Anchor.TOP, left, top, width, 246, count, 0);
                int titleEnd = left + titleX + NullShortcutController.titleFitWidth(top, width, titleX);
                assertTrue(rail.getX() - titleEnd >= 2 * NullShortcutController.HEADER_TITLE_GAP,
                        "rail at " + rail.getX() + " touches title ending at " + titleEnd);
                assertTrue(rail.getX() + rail.getWidth() <= left + width);
            }
        }
        assertEquals(195, NullShortcutController.titleFitWidth(80, 202, 7));
    }

    @Test
    void titleStaysClearOfTheTopRailWhereverItSits() {
        var controller = new NullShortcutController();
        var actions = java.util.List.of(NullShortcutController.Action.values());
        for (int top = 0; top <= 40; top++) {
            var rail = controller.railArea(69, top, 202, 246, actions, null);
            int fit = controller.titleWidthClearOfRail(69, top, 202, 246, actions, null, 7, 6, 9);
            boolean sharesRow = rail.getY() < top + 6 + 9 && top + 6 < rail.getY() + rail.getHeight();
            if (sharesRow) {
                assertTrue(69 + 7 + fit <= rail.getX(), "title runs under the rail at top " + top);
            }
        }
    }

    @Test
    void aTopRailThatWouldShareTheTitleBarMovesToTheLeftWhenThereIsRoom() {
        var top = NullShortcutController.Anchor.TOP;
        // Scale 3: the screen sits 5 px from the top with room beside it, so the rail leaves the title bar.
        assertEquals(NullShortcutController.Anchor.LEFT, NullShortcutController.visibleAnchor(top, 85, 5, 176, 222, 5, 8, null));
        // Scale 2: room above the screen, so the rail stays on top.
        assertEquals(top, NullShortcutController.visibleAnchor(top, 120, 40, 176, 222, 5, 8, null));
        // No room beside it: the rail shares the title bar as before.
        assertEquals(top, NullShortcutController.visibleAnchor(top, 30, 5, 176, 222, 5, 8, null));
        // With no room above, an open side popup draws over the left rail instead of pushing it behind the screen.
        assertEquals(NullShortcutController.Anchor.LEFT, NullShortcutController.visibleAnchor(top, 85, 5, 176, 222, 5, 8, new Rect2i(4, 10, 80, 160)));
        // With room above, a Left rail under an open popup still moves to the top.
        assertEquals(top, NullShortcutController.visibleAnchor(NullShortcutController.Anchor.LEFT, 120, 40, 176, 222, 5, 8, new Rect2i(4, 45, 110, 160)));
        var controller = new NullShortcutController();
        var actions = java.util.List.of(NullShortcutController.Action.values());
        assertEquals(176 - 7, controller.titleWidthClearOfRail(85, 5, 176, 222, actions, null, 7, 6, 9));
    }

    @Test
    void longTitlesCoverTheTitleDecorationAndShortOnesKeepIt() {
        assertFalse(TitleBarDecoration.titleCrosses(TitleBarDecoration.STANDARD_X, 7, 55));
        assertTrue(TitleBarDecoration.titleCrosses(TitleBarDecoration.STANDARD_X, 7, 74));
        assertTrue(TitleBarDecoration.titleCrosses(TitleBarDecoration.STANDARD_X, 7, 121));
        assertFalse(TitleBarDecoration.titleCrosses(TitleBarDecoration.WIDE_X, 7, 105));
    }

    @Test
    void unlinkOptionStaysInsideTheUpgradesScreen() {
        int left = 100;
        int width = 202;
        for (int slotX = 8; slotX <= width - 26; slotX += 18) {
            int x = DeepNullUpgradeScreen.unlinkX(left, width, slotX);
            assertTrue(x >= left && x + 44 <= left + width, "Unlink at slot " + slotX + " runs off the screen");
            assertTrue(x + 44 <= left + slotX || x >= left + slotX + 16, "Unlink covers its own slot at " + slotX);
        }
    }

    @Test
    void aWordWiderThanThePanelShrinksTheTextInsteadOfBreaking() {
        assertEquals(1F, InfoPanelScroll.fitScale(40, 44, 1F));
        assertEquals(2F / 3F, InfoPanelScroll.fitScale(60, 44, 2F / 3F));
        float fitted = InfoPanelScroll.fitScale(64, 44, 1F);
        assertTrue(fitted < 1F);
        assertTrue(64 * fitted <= 44);
        assertTrue(InfoPanelScroll.wrapWidth(44, fitted) >= 64);
    }

    @Test
    void narrowInfoPanelShrinksBodyTextInsteadOfSplittingWords() {
        assertEquals(1F, InfoPanelScroll.textScale(146, 3));
        assertEquals(1F, InfoPanelScroll.textScale(60, 1));
        assertEquals(2F / 3F, InfoPanelScroll.textScale(60, 3));
        assertEquals(0.75F, InfoPanelScroll.textScale(60, 4));
        assertEquals(0.5F, InfoPanelScroll.textScale(60, 2));
        assertEquals(122, InfoPanelScroll.textWidth(146));
        assertEquals(44, InfoPanelScroll.textWidth(60));
        assertEquals(8, InfoPanelScroll.textInset(60));
        assertEquals(66, InfoPanelScroll.wrapWidth(44, 2F / 3F));
        assertEquals(20, InfoPanelScroll.lineAdvance(3, 10, 2F / 3F));
    }

    @Test
    void railStartsAtTopAndPanelScrollStopsAtItsContents() {
        assertEquals(NullShortcutController.Anchor.TOP, NullShortcutController.DEFAULT_ANCHOR);
        var scroll = new InfoPanelScroll();
        scroll.setExtent(190, 130);
        scroll.wheel(-1);
        assertEquals(14, scroll.offset());
        scroll.wheel(-10);
        assertEquals(60, scroll.offset());
        scroll.wheel(10);
        assertEquals(0, scroll.offset());
        scroll.wheel(-1);
        scroll.setExtent(75, 130);
        assertEquals(0, scroll.offset());
    }

    @Test
    void tankHitboxesUseTheFullArtworkNotTheItemSlotSquare() {
        var first = new Rect2i(9, 19, 16, 32);
        var second = new Rect2i(30, 19, 16, 32);
        var hits = new TankHitboxes(java.util.List.of(first, second));
        hits.bind(0, 8, 18);
        hits.bind(1, 29, 18);
        for (double y : new double[]{19, 35, 50.9}) {
            assertEquals(0, hits.indexAt(24.9, y));
            assertTrue(TankHitboxes.contains(hits.forSlot(8, 18), 24.9, y));
            assertEquals(1, hits.indexAt(30, y));
        }
        assertEquals(-1, hits.indexAt(25, 50));
        assertEquals(-1, hits.indexAt(9, 51));
        org.junit.jupiter.api.Assertions.assertNull(hits.forSlot(8, 99));
    }

    @Test
    void fullscreenRecoveryRequiresTheActualOldWindowSize() {
        assertTrue(FullscreenTransition.stale(1024, 768, 2560, 1440, 1024, 768, 1024, 768));
        assertTrue(FullscreenTransition.stale(1024, 768, 2560, 1440, 2560, 1440, 1024, 768));
        assertFalse(FullscreenTransition.stale(1024, 768, 2560, 1440, 2560, 1440, 2560, 1440));
        assertFalse(FullscreenTransition.stale(1024, 768, 2560, 1440, 2560, 1440, 1280, 720));
        assertFalse(FullscreenTransition.stale(1024, 768, 0, 0, 1024, 768, 1024, 768));
    }

    @Test
    void jeiExclusionIncludesTheAnchorButtonForBothNullFamilies() {
        for (int count : new int[]{4, 5}) {
            for (var anchor : NullShortcutController.Anchor.values()) {
                int rightTabClearance = NullShortcutController.RIGHT_TAB_CLEARANCE;
                var area = NullShortcutController.railArea(anchor, 150, 80, 202, 180, count, rightTabClearance);
                if (anchor == NullShortcutController.Anchor.TOP) {
                    assertTrue(area.getX() >= 150 && area.getX() + area.getWidth() <= 352);
                    assertEquals(count * (Math.min(42, (202 - 18) / count - 3) + 3) + 18, area.getWidth());
                    assertEquals(15, area.getHeight());
                } else {
                    assertEquals(42, area.getWidth());
                    assertEquals(count * 18 + 12, area.getHeight());
                    assertEquals(anchor == NullShortcutController.Anchor.LEFT ? 97 : 363 + rightTabClearance, area.getX());
                }
            }
        }
    }

    @Test
    void chipsOnTheRightStayClearOfTheSideTabs() {
        int tabsEnd = 150 + 202 + Math.max(NullTheme.RAIL_WIDTH, NullTheme.LEGACY_RAIL_WIDTH);
        for (var anchor : new NullShortcutController.Anchor[]{NullShortcutController.Anchor.RIGHT, NullShortcutController.Anchor.GAP}) {
            var rail = NullShortcutController.railArea(anchor, 150, 80, 202, 180, 4, NullShortcutController.RIGHT_TAB_CLEARANCE);
            assertTrue(rail.getX() > tabsEnd, anchor + " chips cover the side tabs");
        }
    }

    @Test
    void shortcutStateKeepsPendingAndArmedActionsVisibleWithoutActivatingPendingInput() {
        NullShortcutLegendState state = new NullShortcutLegendState();
        NullShortcutLegendState.Frame pending = state.advance(false, false, false, true, 0.5F);

        assertTrue(pending.active() > 0.0F);
        assertTrue(NullShortcutLegendState.isVisualActive(false, false, true));
        assertFalse(NullShortcutLegendState.isInteractionActive(false, false));
        assertTrue(NullShortcutLegendState.isInteractionActive(false, true));
        assertTrue(NullShortcutLegendState.isInteractionActive(true, false));
    }

    @Test
    void reboundKeyLabelsStayCompact() {
        assertEquals("`", ClientUiText.shortcutKeyToken("Grave Accent"));
        assertEquals("Del", ClientUiText.shortcutKeyToken("Delete"));
        assertEquals("Alt", ClientUiText.shortcutKeyToken("Right Alt"));
        assertEquals("Ctrl", ClientUiText.shortcutKeyToken("Left Control"));
        assertEquals("K", ClientUiText.shortcutKeyToken("k"));
    }

    @Test
    void storedCountsUseCompactThousandsInTheDefaultUi() {
        assertEquals("999", DeepNullCountFormatter.formatCompact(999));
        assertEquals("1K", DeepNullCountFormatter.formatCompact(1_000));
        assertEquals("1.3K", DeepNullCountFormatter.formatCompact(1_307));
    }

    @Test
    void extractionStopsUseTrueKeepAllAndPreserveCustomValues() {
        assertEquals(ItemExtractionMode.KEEP_NONE, NullExtractionPresets.modeAt(0));
        assertEquals(ItemExtractionMode.KEEP_1, NullExtractionPresets.modeAt(1));
        assertEquals(ItemExtractionMode.KEEP_16, NullExtractionPresets.modeAt(2));
        assertEquals(ItemExtractionMode.KEEP_64, NullExtractionPresets.modeAt(3));
        assertEquals(ItemExtractionMode.KEEP_ALL, NullExtractionPresets.modeAt(4));
        assertEquals(32_768, NullExtractionPresets.amountFor(ItemExtractionMode.KEEP_ALL, 32_768));
        assertEquals(ItemExtractionMode.CUSTOM, NullExtractionPresets.modeForTypedAmount(37));
        assertEquals(3, NullExtractionPresets.indexOf(ItemExtractionMode.CUSTOM, 37));
    }

    @Test
    void animationTimingsAndMathMatchTheFeatureContract() {
        assertEquals(400L, NullShortcutActionAnimations.SELECT_MS);
        assertEquals(250L, NullShortcutActionAnimations.SWAP_MS);
        assertEquals(430L, NullShortcutActionAnimations.MERGE_WINDUP_MS + NullShortcutActionAnimations.MERGE_TRAVEL_MS);
        assertEquals(500L, NullShortcutActionAnimations.TANK_MERGE_MS);
        assertEquals(520L, NullShortcutActionAnimations.DELETE_MS);
        assertEquals(28, NullShortcutActionAnimations.DELETE_FRAGMENT_COUNT);
        assertEquals(360L, NullShortcutActionAnimations.CYCLE_TWEEN_MS + NullShortcutActionAnimations.CYCLE_RETURN_MS);

        NullShortcutActionAnimations.SlotRect bounds = NullShortcutActionAnimations.SlotRect.from(new Rect2i(0, 0, 16, 16));
        assertEquals(1.5F, NullShortcutActionAnimations.selectFrame(bounds, 200L).scale(), 0.02F);
        assertEquals(500, NullShortcutActionAnimations.tankMergeAmount(0, 1000, 250L), 2);
        assertEquals(180L, NullShortcutActionAnimations.tankSwapFlowDurationMs(1, 0, 1000));
        assertEquals(1000L, NullShortcutActionAnimations.tankSwapFlowDurationMs(1000, 1000, 1000));
        assertEquals(28, NullShortcutActionAnimations.deleteFragments(bounds, 0xFF336699).size());
    }
}
