package dev.weaponleveling.gametest;

import com.mojang.authlib.GameProfile;
import dev.weaponleveling.WeaponLevelingMod;
import dev.weaponleveling.integration.WeaponComponents;
import dev.weaponleveling.config.ServerConfig;
import dev.weaponleveling.core.model.WeaponProgress;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

@EventBusSubscriber(modid = WeaponLevelingMod.MOD_ID)
public final class WeaponCombatGameTests {
    private static final Map<Identifier, Consumer<GameTestHelper>> TESTS = Map.of(
            id("sword_kill_gives_xp"), WeaponCombatGameTests::swordKillGivesXp,
            id("spear_stab_kill_gives_xp"), WeaponCombatGameTests::spearStabKillGivesXp,
            id("off_hand_spear_charge_gives_xp_to_spear"), WeaponCombatGameTests::offHandSpearChargeGivesXpToSpear,
            id("mace_smash_kill_gives_xp"), WeaponCombatGameTests::maceSmashKillGivesXp,
            id("thorns_kill_gives_no_xp"), WeaponCombatGameTests::thornsKillGivesNoXp,
            id("custom_xp_table_is_read_from_config"), WeaponCombatGameTests::customXpTableIsReadFromConfig,
            id("broken_mob_armor_runs_the_break_callback"), WeaponCombatGameTests::brokenMobArmorRunsTheBreakCallback);

    private WeaponCombatGameTests() {
    }

    @SubscribeEvent
    public static void registerFunctions(RegisterEvent event) {
        TESTS.forEach((id, test) -> event.register(Registries.TEST_FUNCTION, id, () -> test));
    }

    @SubscribeEvent
    public static void registerTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(id("default"));
        for (Identifier id : TESTS.keySet()) {
            event.registerTest(id, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id),
                    new TestData<>(environment, id("empty"), 100, 0, true)));
        }
    }

    private static void swordKillGivesXp(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack sword = hold(player, InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        hit(helper, player.damageSources().playerAttack(player));
        assertXp(helper, sword, true);
    }

    private static void spearStabKillGivesXp(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack spear = hold(player, InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SPEAR));
        player.stabAttack(EquipmentSlot.MAINHAND, zombie(helper), 100, true, true, false);
        assertXp(helper, spear, true);
    }

    private static void offHandSpearChargeGivesXpToSpear(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack sword = hold(player, InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        ItemStack spear = hold(player, InteractionHand.OFF_HAND, new ItemStack(Items.IRON_SPEAR));
        player.startUsingItem(InteractionHand.OFF_HAND);
        player.stabAttack(EquipmentSlot.OFFHAND, zombie(helper), 100, true, true, false);
        helper.assertTrue(xp(sword) == 0, "sword got the spear's xp");
        assertXp(helper, spear, true);
    }

    private static void maceSmashKillGivesXp(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack mace = hold(player, InteractionHand.MAIN_HAND, new ItemStack(Items.MACE));
        hit(helper, player.damageSources().mace(player));
        assertXp(helper, mace, true);
    }

    private static void thornsKillGivesNoXp(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack sword = hold(player, InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        hit(helper, player.damageSources().thorns(player));
        assertXp(helper, sword, false);
    }

    private static void customXpTableIsReadFromConfig(GameTestHelper helper) {
        @SuppressWarnings({"unchecked", "rawtypes"})
        ModConfigSpec.ConfigValue<List<?>> table = (ModConfigSpec.ConfigValue) ServerConfig.XP_TABLE;
        List<?> previous = table.get();
        table.set(List.of(10, 20));
        try {
            helper.assertTrue(ServerConfig.effectiveXpTable().size() == 2, "custom xp table was ignored");
        } finally {
            table.set(previous);
        }
        helper.succeed();
    }

    private static void brokenMobArmorRunsTheBreakCallback(GameTestHelper helper) {
        ItemStack helmet = new ItemStack(Items.IRON_HELMET);
        AtomicBoolean brokenCallback = new AtomicBoolean();
        helmet.hurtAndBreak(10000, helper.getLevel(), zombie(helper), item -> brokenCallback.set(true));
        helper.assertTrue(helmet.isEmpty(), "helmet did not break");
        helper.assertTrue(brokenCallback.get(), "break callback was skipped");
        helper.succeed();
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    private static ItemStack hold(ServerPlayer player, InteractionHand hand, ItemStack stack) {
        player.setItemInHand(hand, stack);
        return player.getItemInHand(hand);
    }

    private static Zombie zombie(GameTestHelper helper) {
        Zombie zombie = new Zombie(helper.getLevel());
        zombie.setPos(helper.absoluteVec(Vec3.ZERO));
        helper.getLevel().addFreshEntity(zombie);
        return zombie;
    }

    private static void hit(GameTestHelper helper, DamageSource source) {
        Zombie zombie = zombie(helper);
        zombie.hurtServer(helper.getLevel(), source, 100);
        helper.assertTrue(zombie.isDeadOrDying(), "zombie survived");
    }

    private static void assertXp(GameTestHelper helper, ItemStack weapon, boolean expected) {
        long xp = xp(weapon);
        helper.assertTrue(xp > 0 == expected, "weapon xp after the kill is " + xp);
        helper.succeed();
    }

    private static long xp(ItemStack weapon) {
        WeaponProgress progress = weapon.get(WeaponComponents.PROGRESS.get());
        return progress == null ? 0 : progress.totalXp();
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(WeaponLevelingMod.MOD_ID, path);
    }
}
