package dev.weaponleveling.gametest;

import dev.weaponleveling.WeaponLevelingMod;
import dev.weaponleveling.config.ServerConfig;
import dev.weaponleveling.core.model.WeaponProgress;
import dev.weaponleveling.integration.WeaponComponents;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

@GameTestHolder(WeaponLevelingMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WeaponCombatGameTests {
    @GameTest(template = "empty")
    public static void swordKillGivesXp(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack sword = hold(player, InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        hit(helper, player.damageSources().playerAttack(player));
        assertXp(helper, sword, true);
    }

    @GameTest(template = "empty")
    public static void thornsKillGivesNoXp(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack sword = hold(player, InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        hit(helper, player.damageSources().thorns(player));
        assertXp(helper, sword, false);
    }

    @GameTest(template = "empty")
    public static void customXpTableIsReadFromConfig(GameTestHelper helper) {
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

    @GameTest(template = "empty")
    public static void brokenMobArmorRunsTheBreakCallback(GameTestHelper helper) {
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
        zombie.hurt(source, 100);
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
}
