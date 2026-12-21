package mod.gottsch.neo.gmmtest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.function.Consumer;

/**
 * Headless smoke tests ({@code ./gradlew runGameTestServer}): every gmmtest mob is spawned on a
 * stone floor and ticked for three seconds. A mob whose AI, synched data or save path throws takes
 * the server down with it, so a green run means every gmm mob constructs, finalizes and ticks on
 * 26.1.2. It does not test behaviour; that is still the in-game checklist.
 * <p>
 * 26.1 registers each test as a function in {@code Registries.TEST_FUNCTION} plus a test instance
 * that names it, in place of 1.21.1's {@code @GameTestGenerator}.
 * <p>
 * The game test server needs no EULA, unlike {@code runServer}.
 */
public final class GMMSmokeTests {
    private static final Identifier TEMPLATE = Identifier.fromNamespaceAndPath(GMMTest.MOD_ID, "smoke_floor");
    private static final int TICKS = 60;

    private GMMSmokeTests() { }

    static void onRegister(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> {
            for (GMMTestEntities.MobEntry<?> mob : GMMTestEntities.MOBS) {
                Consumer<net.minecraft.gametest.framework.GameTestHelper> test = helper -> spawnAndTick(helper, mob);
                registry.register(id(mob), test);
            }
        });
    }

    static void onRegisterTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(
                Identifier.fromNamespaceAndPath(GMMTest.MOD_ID, "default"));
        for (GMMTestEntities.MobEntry<?> mob : GMMTestEntities.MOBS) {
            event.registerTest(id(mob), new FunctionGameTestInstance(
                    ResourceKey.create(Registries.TEST_FUNCTION, id(mob)),
                    new TestData<>(environment, TEMPLATE, TICKS + 40, 0, true, Rotation.NONE,
                            false, 1, 1, false, 4)));
        }
    }

    private static void spawnAndTick(GameTestHelper helper, GMMTestEntities.MobEntry<?> mob) {
        helper.spawn(mob.type().get(), new BlockPos(2, 1, 2));
        helper.runAfterDelay(TICKS, helper::succeed);
    }

    private static Identifier id(GMMTestEntities.MobEntry<?> mob) {
        return Identifier.fromNamespaceAndPath(GMMTest.MOD_ID, "spawn_" + mob.name());
    }
}
