package dev.deepdaddyttv.deepnullreforged.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.function.Consumer;

/** A DampNull's filter with real Mekanism tanks and tubes. Without Mekanism there is nothing to test. */
@PrefixGameTestTemplate(false)
public final class ChemicalFilterGameTests {
    private ChemicalFilterGameTests() {
    }

    private static void withMekanism(GameTestHelper helper, Supplier test) {
        if (ModList.get().isLoaded("mekanism")) {
            test.get().accept(helper);
        } else {
            helper.succeed();
        }
    }

    /** Keeps the Mekanism classes unloaded until the test really runs. */
    private interface Supplier {
        Consumer<GameTestHelper> get();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void docked_dampnull_takes_allowed_refuses_blocked_and_swallows_discarded_chemicals(GameTestHelper helper) {
        withMekanism(helper, () -> ChemicalFilterTestSupport::dockedLists);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void a_locked_dampnull_swallows_no_chemicals(GameTestHelper helper) {
        withMekanism(helper, () -> ChemicalFilterTestSupport::lockedSwallowsNothing);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void a_real_tube_carries_chemicals_into_a_docked_dampnull_by_its_lists(GameTestHelper helper) {
        withMekanism(helper, () -> ChemicalFilterTestSupport::tube);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void a_real_tube_keeps_a_discarded_chemical_the_filter_does_not_let_in(GameTestHelper helper) {
        withMekanism(helper, () -> ChemicalFilterTestSupport::tubeKeptOut);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void pull_sides_and_controllers_destroy_discarded_chemicals(GameTestHelper helper) {
        withMekanism(helper, () -> ChemicalFilterTestSupport::pullSidesAndController);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void a_controller_destroys_a_chemical_only_when_no_dampnull_stores_it(GameTestHelper helper) {
        withMekanism(helper, () -> ChemicalFilterTestSupport::controllerOrder);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void pull_sides_leave_a_chemical_without_room_in_its_tank(GameTestHelper helper) {
        withMekanism(helper, () -> ChemicalFilterTestSupport::pullWithoutRoom);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void held_dampnull_leaves_discarded_and_blocked_chemicals_in_the_tank(GameTestHelper helper) {
        withMekanism(helper, () -> ChemicalFilterTestSupport::held);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void a_chemical_blocked_after_storing_is_not_lost_when_the_tank_refuses_it(GameTestHelper helper) {
        withMekanism(helper, () -> ChemicalFilterTestSupport::refusedPush);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void a_filled_tank_item_and_a_viewer_ingredient_name_their_chemical(GameTestHelper helper) {
        withMekanism(helper, () -> ChemicalFilterTestSupport::entries);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void the_workbench_makes_the_chemical_upgrade(GameTestHelper helper) {
        withMekanism(helper, () -> ChemicalFilterTestSupport::workbenchRecipe);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void a_disabled_chemical_upgrade_keeps_the_stored_chemicals(GameTestHelper helper) {
        withMekanism(helper, () -> ChemicalFilterTestSupport::disabledUpgrade);
    }
}
