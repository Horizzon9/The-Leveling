package dev.weaponleveling.gametest;

import dev.weaponleveling.config.ServerConfig;
import dev.weaponleveling.core.model.WeaponProgress;
import dev.weaponleveling.integration.WeaponComponents;
import dev.weaponleveling.platform.config.ModConfigSpec;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

public final class WeaponCombatGameTests {
    @GameTest
    public void swordKillGivesXp(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack sword = hold(player, InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        hit(helper, player.damageSources().playerAttack(player));
        assertXp(helper, sword, true);
    }

    @GameTest
    public void spearStabKillGivesXp(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack spear = hold(player, InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SPEAR));
        player.stabAttack(EquipmentSlot.MAINHAND, zombie(helper), 100, true, true, false);
        assertXp(helper, spear, true);
    }

    @GameTest
    public void offHandSpearChargeGivesXpToSpear(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack sword = hold(player, InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        ItemStack spear = hold(player, InteractionHand.OFF_HAND, new ItemStack(Items.IRON_SPEAR));
        player.startUsingItem(InteractionHand.OFF_HAND);
        player.stabAttack(EquipmentSlot.OFFHAND, zombie(helper), 100, true, true, false);
        helper.assertTrue(xp(sword) == 0, "sword got the spear's xp");
        assertXp(helper, spear, true);
    }

    @GameTest
    public void maceSmashKillGivesXp(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack mace = hold(player, InteractionHand.MAIN_HAND, new ItemStack(Items.MACE));
        hit(helper, player.damageSources().mace(player));
        assertXp(helper, mace, true);
    }

    @GameTest
    public void thornsKillGivesNoXp(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack sword = hold(player, InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        hit(helper, player.damageSources().thorns(player));
        assertXp(helper, sword, false);
    }

    @GameTest
    public void customXpTableIsReadFromConfig(GameTestHelper helper) {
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

    @GameTest
    public void brokenMobArmorRunsTheBreakCallback(GameTestHelper helper) {
        ItemStack helmet = new ItemStack(Items.IRON_HELMET);
        AtomicBoolean brokenCallback = new AtomicBoolean();
        helmet.hurtAndBreak(10000, helper.getLevel(), null, item -> brokenCallback.set(true));
        helper.assertTrue(helmet.isEmpty(), "helmet did not break");
        helper.assertTrue(brokenCallback.get(), "break callback was skipped");
        helper.succeed();
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = FakePlayer.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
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
}
