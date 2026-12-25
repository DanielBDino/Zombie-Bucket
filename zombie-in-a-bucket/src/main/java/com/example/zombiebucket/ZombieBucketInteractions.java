package com.example.zombiebucket;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.util.ProblemReporter;

/**
 * Interaction layer for the vanilla bucket. No item or entity is registered
 * by this mod; the serialized entity tree is stored in minecraft:custom_data.
 */
public final class ZombieBucketInteractions {
    private static final String ENTITY_DATA_KEY = "zombie_in_a_bucket:entity";

    private ZombieBucketInteractions() {}

    public static void register() {
        UseEntityCallback.EVENT.register(ZombieBucketInteractions::tryCapture);
        UseBlockCallback.EVENT.register(ZombieBucketInteractions::tryReleaseOnBlock);
        UseItemCallback.EVENT.register(ZombieBucketInteractions::tryReleaseInAir);
    }

    private static InteractionResult tryCapture(Player player, Level level,
            net.minecraft.world.InteractionHand hand, Entity target,
            net.minecraft.world.phys.EntityHitResult hitResult) {
        ItemStack held = player.getItemInHand(hand);
        if (player.isSpectator()) {
            return InteractionResult.PASS;
        }
        // A filled bucket must not be used on entities: vanilla would treat it
        // as empty (e.g. milking a cow) and the captured mob would be lost.
        if (isFilledBucket(held)) {
            return InteractionResult.FAIL;
        }
        if (!held.is(Items.BUCKET) || !(target instanceof Zombie)) {
            return InteractionResult.PASS;
        }

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel) || !target.isAlive()
                || target.isPassenger() || target.isVehicle()) {
            return InteractionResult.FAIL;
        }

        CompoundTag serialized = serializeEntity(target);
        if (serialized == null) {
            return InteractionResult.FAIL;
        }

        ItemStack filledBucket = held.copyWithCount(1);
        CustomData previousData = held.get(DataComponents.CUSTOM_DATA);
        CompoundTag root = previousData == null ? new CompoundTag() : previousData.copyTag();
        root.put(ENTITY_DATA_KEY, serialized);
        filledBucket.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        filledBucket.set(DataComponents.CUSTOM_NAME, Component.literal(getBucketName(target)));

        held.shrink(1);
        if (held.isEmpty()) {
            player.setItemInHand(hand, filledBucket);
        } else if (!player.getInventory().add(filledBucket)) {
            player.drop(filledBucket, false);
        }

        target.discard();
        return InteractionResult.SUCCESS;
    }

    private static InteractionResult tryReleaseOnBlock(Player player, Level level,
            net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (!isFilledBucket(held) || player.isSpectator()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.FAIL;
        }

        BlockPos spawnPos = hit.getBlockPos().relative(hit.getDirection());
        if (!release(serverLevel, player, held, Vec3.atBottomCenterOf(spawnPos))) {
            return InteractionResult.FAIL;
        }
        return InteractionResult.SUCCESS;
    }

    private static InteractionResult tryReleaseInAir(Player player, Level level,
            net.minecraft.world.InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!isFilledBucket(held) || player.isSpectator()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.FAIL;
        }

        Vec3 spawnPos = player.position().add(player.getLookAngle().scale(1.6));
        spawnPos = new Vec3(spawnPos.x, Math.max(spawnPos.y, level.getMinY()), spawnPos.z);
        return release(serverLevel, player, held, spawnPos)
                ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    private static boolean isFilledBucket(ItemStack stack) {
        if (!stack.is(Items.BUCKET)) return false;
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        return customData != null && customData.copyTag().contains(ENTITY_DATA_KEY);
    }

    private static CompoundTag serializeEntity(Entity entity) {
        try (ProblemReporter.ScopedCollector reporter =
                     new ProblemReporter.ScopedCollector(entity.problemPath(), ZombieBucketMod.LOGGER)) {
            TagValueOutput output = TagValueOutput.createWithContext(reporter, entity.registryAccess());
            if (!entity.saveAsPassenger(output)) return null;
            return output.buildResult();
        } catch (Exception exception) {
            ZombieBucketMod.LOGGER.error("Could not serialize zombie for bucket", exception);
            return null;
        }
    }

    private static boolean release(ServerLevel level, Player player, ItemStack bucket, Vec3 position) {
        CustomData customData = bucket.get(DataComponents.CUSTOM_DATA);
        if (customData == null) return false;
        CompoundTag root = customData.copyTag();
        if (!root.contains(ENTITY_DATA_KEY)) return false;

        CompoundTag entityTag = root.getCompound(ENTITY_DATA_KEY).orElse(null);
        if (entityTag == null) return false;

        Entity restored = EntityType.loadEntityRecursive(
                entityTag, level, EntitySpawnReason.LOAD, entity -> entity);
        if (restored == null) return false;

        restored.snapTo(position.x, position.y, position.z, player.getYRot(), 0.0F);
        if (!level.noCollision(restored) || !level.addFreshEntity(restored)) {
            restored.discard();
            return false;
        }

        clearCapturedPayload(bucket, root);
        bucket.remove(DataComponents.CUSTOM_NAME);
        return true;
    }

    /** Remove only our payload so unrelated custom data from other mods survives. */
    private static void clearCapturedPayload(ItemStack bucket, CompoundTag root) {
        root.remove(ENTITY_DATA_KEY);
        if (root.isEmpty()) {
            bucket.remove(DataComponents.CUSTOM_DATA);
        } else {
            bucket.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        }
    }

    private static String getBucketName(Entity entity) {
        Component customName = entity.getCustomName();
        if (customName != null) return "Bucket: " + customName.getString();
        return "Bucket: " + BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath()
                .replace('_', ' ');
    }
}
