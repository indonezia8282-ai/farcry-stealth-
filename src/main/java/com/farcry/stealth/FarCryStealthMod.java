package com.farcry.stealth;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.util.*;
import java.util.function.Supplier;

@Mod("farcry_stealth")
public class FarCryStealthMod {
    public static final String MODID = "farcry_stealth";
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static final Map<String, MobStealthData> SERVER_MOB_DATA = new HashMap<>();
    private static final Map<String, Long> NEUTRAL_ANGER_UNTIL = new HashMap<>();
    private static final Map<UUID, Boolean> CRAWLING_PLAYERS = new HashMap<>();
    private static final Map<UUID, Long> RECENT_LOUD_SOUND = new HashMap<>();

    public static final Map<Integer, Integer> CLIENT_MOB_STATE = new HashMap<>();
    public static final List<DetectionArcData> CLIENT_ARCS = new ArrayList<>();
    public static boolean CLIENT_IS_CRAWLING = false;
    public static boolean CLIENT_DEBUG_VISION = false;

    public FarCryStealthMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        modEventBus.addListener(this::setup);
        MinecraftForge.EVENT_BUS.register(this);

        if (FMLEnvironment.dist == Dist.CLIENT) {
            modEventBus.addListener(ClientEvents::registerKeys);
            modEventBus.addListener(ClientEvents::onRenderGui);
            MinecraftForge.EVENT_BUS.register(ClientEvents.class);

            ModLoadingContext.get().registerExtensionPoint(
                    ConfigScreenHandler.ConfigScreenFactory.class,
                    () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new StealthConfigScreen(parent))
            );
        }
    }

    private void setup(final FMLCommonSetupEvent event) {
        int id = 0;
        CHANNEL.registerMessage(id++, CrawlPacket.class, CrawlPacket::encode, CrawlPacket::decode, CrawlPacket::handle);
        CHANNEL.registerMessage(id++, SyncDetectionPacket.class, SyncDetectionPacket::encode, SyncDetectionPacket::decode, SyncDetectionPacket::handle);
        CHANNEL.registerMessage(id++, GunshotPacket.class, GunshotPacket::encode, GunshotPacket::decode, GunshotPacket::handle);
    }

    private static String pairKey(Mob mob, Player player) {
        return mob.getUUID() + ":" + player.getUUID();
    }

    private static MobStealthData getMobData(Mob mob, Player player) {
        return SERVER_MOB_DATA.computeIfAbsent(pairKey(mob, player), k -> new MobStealthData());
    }

    public static boolean isWearingGoldArmor(Player player) {
        for (ItemStack armor : player.getArmorSlots()) {
            if (!armor.isEmpty() && armor.getItem() instanceof ArmorItem armorItem) {
                if (armorItem.getMaterial() == ArmorMaterials.GOLD) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isPureVanillaMob(Mob mob) {
        return mob instanceof Warden || mob instanceof Fox || mob instanceof Pufferfish || mob instanceof Goat;
    }

    public static boolean isConditionalNeutralMob(Mob mob) {
        return mob instanceof NeutralMob
                || mob instanceof AbstractPiglin
                || mob instanceof Spider
                || mob instanceof Drowned;
    }

    private static void provokeMob(Mob mob, Player player, long durationTicks) {
        NEUTRAL_ANGER_UNTIL.put(pairKey(mob, player), mob.level().getGameTime() + durationTicks);
        if (mob instanceof NeutralMob neutral) {
            neutral.setPersistentAngerTarget(player.getUUID());
            neutral.startPersistentAngerTimer();
        }
        if (mob instanceof AbstractPiglin piglin) {
            try {
                piglin.getBrain().setMemoryWithExpiry(MemoryModuleType.ANGRY_AT, player.getUUID(), durationTicks);
                piglin.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, player);
            } catch (Exception ignored) {
            }
        }
        mob.setTarget(player);
    }

    private static void provokePack(Mob target, Player player, double radius, long durationTicks) {
        provokeMob(target, player, durationTicks);
        AABB box = target.getBoundingBox().inflate(radius);
        for (Mob ally : target.level().getEntitiesOfClass(Mob.class, box)) {
            if (!ally.isAlive() || ally == target) continue;
            if (ally instanceof TamableAnimal tame && tame.isTame()) continue;
            boolean sameGroup = (ally.getClass() == target.getClass())
                    || (target instanceof AbstractPiglin && ally instanceof AbstractPiglin && !ally.isBaby());
            if (sameGroup) {
                provokeMob(ally, player, durationTicks);
            }
        }
    }

    private static void calmNeutralMob(Mob mob, Player player) {
        if (mob.getTarget() == player) {
            mob.setTarget(null);
        }
        if (mob.getLastHurtByMob() == player) {
            mob.setLastHurtByMob(null);
        }
        if (mob instanceof NeutralMob neutral && player.getUUID().equals(neutral.getPersistentAngerTarget())) {
            neutral.stopBeingAngry();
        }
        if (mob instanceof AbstractPiglin piglin) {
            try {
                Optional<UUID> angry = piglin.getBrain().getMemory(MemoryModuleType.ANGRY_AT);
                if (angry.isPresent() && angry.get().equals(player.getUUID())) {
                    piglin.getBrain().eraseMemory(MemoryModuleType.ANGRY_AT);
                    piglin.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
                }
            } catch (Exception ignored) {
            }
        }
    }

    public static boolean isLookingAtEndermanEyes(Player player, EnderMan enderman) {
        ItemStack helmet = player.getInventory().armor.get(3);
        if (helmet.is(Blocks.CARVED_PUMPKIN.asItem())) return false;
        Vec3 viewVec = player.getViewVector(1.0F).normalize();
        Vec3 toEnderman = new Vec3(
                enderman.getX() - player.getX(),
                enderman.getEyeY() - player.getEyeY(),
                enderman.getZ() - player.getZ()
        );
        double dist = toEnderman.length();
        if (dist > 64.0 || dist < 0.01) return false;
        double dot = viewVec.dot(toEnderman.normalize());
        return dot > 1.0 - 0.025 / dist && hasDirectLineOfSight(enderman, player);
    }

    private static boolean shouldNeutralBeAngry(Mob mob, Player player) {
        if (mob instanceof TamableAnimal tamable && tamable.isTame()) {
            return false;
        }
        long now = mob.level().getGameTime();
        String key = pairKey(mob, player);
        if (NEUTRAL_ANGER_UNTIL.getOrDefault(key, 0L) > now) {
            return true;
        }
        if (mob instanceof EnderMan enderman && isLookingAtEndermanEyes(player, enderman)) {
            NEUTRAL_ANGER_UNTIL.put(key, now + 600L);
            return true;
        }
        if (mob instanceof PolarBear bear && !bear.isBaby()) {
            List<PolarBear> cubs = bear.level().getEntitiesOfClass(PolarBear.class, bear.getBoundingBox().inflate(8.0), PolarBear::isBaby);
            if (!cubs.isEmpty() && bear.distanceTo(player) <= 8.0 && hasDirectLineOfSight(bear, player)) {
                NEUTRAL_ANGER_UNTIL.put(key, now + 400L);
                return true;
            }
        }
        if (mob instanceof PiglinBrute) {
            return true;
        }
        if (mob instanceof Piglin && !isWearingGoldArmor(player)) {
            return true;
        }
        if (mob instanceof Spider && mob.getLightLevelDependentMagicValue() < 0.5F) {
            return true;
        }
        if (mob instanceof Drowned && (!mob.level().isDay() || mob.isInWater())) {
            return true;
        }
        return false;
    }

    private static boolean isHoldingUnsilencedTaczGun(Player player) {
        var stack = player.getMainHandItem();
        if (stack.isEmpty()) return false;
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key == null || !key.toString().toLowerCase(Locale.ROOT).contains("tacz")) return false;
        if (!stack.hasTag()) return true;
        String nbt = stack.getTag().toString().toLowerCase(Locale.ROOT);
        return !nbt.contains("silencer") && !nbt.contains("suppressor") && !nbt.contains("muffler");
    }

    public static void handleServerGunshot(ServerPlayer shooter) {
        if (shooter == null || !isHoldingUnsilencedTaczGun(shooter)) return;
        ServerLevel level = shooter.serverLevel();
        Vec3 pos = shooter.position();
        RECENT_LOUD_SOUND.put(shooter.getUUID(), level.getGameTime());

        double radius = 48.0;
        AABB box = new AABB(pos.x - radius, pos.y - 24, pos.z - radius, pos.x + radius, pos.y + 24, pos.z + radius);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, box)) {
            if (!(mob instanceof Enemy) || !mob.isAlive()) continue;
            if (isPureVanillaMob(mob) || isConditionalNeutralMob(mob)) continue;

            MobStealthData data = getMobData(mob, shooter);
            data.lastKnownPos = pos;
            data.investigateTicks = 120;
            if (data.state < 2) {
                data.state = 1;
                data.suspicion = Math.max(data.suspicion, 85);
                mob.getLookControl().setLookAt(pos.x, pos.y + 1.0, pos.z, 30.0F, 30.0F);
                mob.getNavigation().moveTo(pos.x, pos.y, pos.z, 1.25);
            }
        }
    }

    @SubscribeEvent
    public void onBulletSpawn(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        Entity entity = event.getEntity();
        ResourceLocation typeKey = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        if (typeKey != null && typeKey.toString().toLowerCase(Locale.ROOT).contains("bullet")) {
            Player nearest = event.getLevel().getNearestPlayer(entity, 3.0);
            if (nearest instanceof ServerPlayer serverPlayer) {
                serverPlayer.server.execute(() -> handleServerGunshot(serverPlayer));
            }
        }
    }

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        if (player == null || player.isCreative()) return;
        BlockState state = event.getState();
        if (state.is(Blocks.BEE_NEST) || state.is(Blocks.BEEHIVE)) {
            AABB box = new AABB(event.getPos()).inflate(24.0);
            for (Bee bee : player.level().getEntitiesOfClass(Bee.class, box)) {
                provokeMob(bee, player, 600L);
            }
        } else if (state.getBlock().getDescriptionId().contains("gold") || state.is(Blocks.CHEST) || state.is(Blocks.BARREL) || state.is(Blocks.ENDER_CHEST)) {
            AABB box = new AABB(event.getPos()).inflate(16.0);
            for (Piglin piglin : player.level().getEntitiesOfClass(Piglin.class, box)) {
                if (!piglin.isBaby()) {
                    provokeMob(piglin, player, 600L);
                }
            }
        }
    }

    @SubscribeEvent
    public void onContainerOpen(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (player == null || player.level().isClientSide() || player.isCreative()) return;
        BlockState state = event.getLevel().getBlockState(event.getPos());
        if (state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST) || state.is(Blocks.BARREL) || state.is(Blocks.SHULKER_BOX)) {
            AABB box = new AABB(event.getPos()).inflate(16.0);
            for (Piglin piglin : player.level().getEntitiesOfClass(Piglin.class, box)) {
                if (!piglin.isBaby()) {
                    provokeMob(piglin, player, 600L);
                }
            }
        }
    }

    public static boolean isPlayerInGrass(Player player) {
        Level level = player.level();
        BlockPos feetPos = player.blockPosition();
        BlockPos headPos = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        return isConcealingBlock(level.getBlockState(feetPos)) || isConcealingBlock(level.getBlockState(headPos))
                || isConcealingBlock(level.getBlockState(feetPos.below()));
    }

    private static boolean isConcealingBlock(BlockState state) {
        Block b = state.getBlock();
        return b instanceof TallGrassBlock || b instanceof DoublePlantBlock ||
                b == Blocks.GRASS || b == Blocks.TALL_GRASS || b == Blocks.FERN || b == Blocks.LARGE_FERN ||
                b == Blocks.SWEET_BERRY_BUSH || b == Blocks.VINE || b == Blocks.SEAGRASS || b == Blocks.TALL_SEAGRASS;
    }

    public static boolean isWithinVisionCone(Mob mob, Entity target) {
        float headYawRad = mob.getYHeadRot() * Mth.DEG_TO_RAD;
        Vec3 mobLookFlat = new Vec3(-Math.sin(headYawRad), 0, Math.cos(headYawRad)).normalize();
        Vec3 toTarget = target.position().subtract(mob.position());
        Vec3 toTargetFlat = new Vec3(toTarget.x, 0, toTarget.z).normalize();
        if (mobLookFlat.lengthSqr() < 0.001 || toTargetFlat.lengthSqr() < 0.001) return true;
        double dot = mobLookFlat.dot(toTargetFlat);
        return dot >= 0.4226;
    }

    public static boolean hasDirectLineOfSight(Mob mob, Entity target) {
        Vec3 start = mob.getEyePosition();
        Vec3 end = target.getEyePosition();
        BlockHitResult result = mob.level().clip(new ClipContext(
                start, end, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mob
        ));
        return result.getType() == HitResult.Type.MISS;
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        boolean crawling = player.level().isClientSide ? CLIENT_IS_CRAWLING : CRAWLING_PLAYERS.getOrDefault(player.getUUID(), false);
        if (crawling && !player.isSwimming() && !player.isFallFlying() && !player.isPassenger()) {
            player.setForcedPose(Pose.SWIMMING);
        } else if (player.getForcedPose() == Pose.SWIMMING) {
            player.setForcedPose(null);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onTargetChange(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob)) return;
        if (mob.level().isClientSide()) return;
        if (!(event.getNewTarget() instanceof Player player)) return;
        if (player.isCreative() || player.isSpectator()) return;
        if (isPureVanillaMob(mob)) return;

        if (isConditionalNeutralMob(mob)) {
            if (!shouldNeutralBeAngry(mob, player)) {
                event.setCanceled(true);
            }
            return;
        }

        if (!(mob instanceof Enemy)) return;
        MobStealthData data = getMobData(mob, player);
        if (data.state == 2) return;

        boolean inCone = isWithinVisionCone(mob, player);
        boolean canSee = hasDirectLineOfSight(mob, player);
        boolean isSneaking = player.isCrouching() || CRAWLING_PLAYERS.getOrDefault(player.getUUID(), false);
        boolean inGrass = isPlayerInGrass(player);
        double dist = mob.distanceTo(player);
        long lastLoud = RECENT_LOUD_SOUND.getOrDefault(player.getUUID(), 0L);

        if (mob.level().getGameTime() - lastLoud <= 100) {
            if (canSee && !(inGrass && isSneaking && dist > 2.5)) {
                data.state = 2;
                data.suspicion = 100;
                data.lastKnownPos = player.position();
                return;
            } else {
                data.state = 1;
                data.suspicion = Math.max(data.suspicion, 85);
                if (data.lastKnownPos == null) data.lastKnownPos = player.position();
                data.investigateTicks = 120;
                mob.getNavigation().moveTo(data.lastKnownPos.x, data.lastKnownPos.y, data.lastKnownPos.z, 1.25);
                event.setCanceled(true);
                return;
            }
        }

        if (!inCone || !canSee) {
            event.setCanceled(true);
            return;
        }
        if (inGrass && isSneaking && dist > 2.5) {
            event.setCanceled(true);
            return;
        }
        if (data.suspicion < 100) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.level.isClientSide) return;

        for (ServerPlayer player : event.level.getServer().getPlayerList().getPlayers()) {
            if (player.level() != event.level) continue;
            List<DetectionArcData> arcs = new ArrayList<>();
            long now = event.level.getGameTime();

            for (Entity entity : event.level.getEntities(player, player.getBoundingBox().inflate(48.0))) {
                if (!(entity instanceof Mob mob) || !mob.isAlive()) continue;
                if (isPureVanillaMob(mob)) continue;

                if (isConditionalNeutralMob(mob)) {
                    if (!shouldNeutralBeAngry(mob, player)) {
                        calmNeutralMob(mob, player);
                    } else if (mob.getTarget() == null && mob.distanceTo(player) <= 24.0) {
                        mob.setTarget(player);
                    }
                    continue;
                }

                if (!(mob instanceof Enemy)) continue;
                MobStealthData data = getMobData(mob, player);

                if (now % 2 != 0) {
                    if (data.state > 0 || data.suspicion > 0) {
                        arcs.add(new DetectionArcData(mob.getId(), mob.getX(), mob.getZ(), data.suspicion, data.state));
                    }
                    continue;
                }

                double followRange = mob.getAttributeValue(Attributes.FOLLOW_RANGE);
                double dist = mob.distanceTo(player);
                boolean isCrawling = CRAWLING_PLAYERS.getOrDefault(player.getUUID(), false);
                boolean inGrass = isPlayerInGrass(player);
                boolean isSneaking = player.isCrouching() || isCrawling;

                double effectiveRange = followRange;
                if (inGrass && isSneaking) {
                    effectiveRange = 2.5;
                } else if (inGrass || isCrawling) {
                    effectiveRange *= 0.4;
                } else if (isSneaking) {
                    effectiveRange *= 0.75;
                }

                boolean visibleNow = !player.isCreative() && !player.isSpectator()
                        && dist <= effectiveRange
                        && isWithinVisionCone(mob, player)
                        && hasDirectLineOfSight(mob, player);

                if (visibleNow) {
                    data.lastKnownPos = player.position();
                    data.lostSightTicks = 0;
                    data.investigateTicks = 0;
                    if (data.state < 2) {
                        int speed = (inGrass && isSneaking) ? 10 : (dist < 6.0 ? 25 : 12);
                        data.suspicion += speed;
                        data.state = 1;
                        mob.getLookControl().setLookAt(player, 30.0F, 30.0F);
                        if (data.suspicion >= 100) {
                            data.suspicion = 100;
                            data.state = 2;
                            mob.setTarget(player);
                        }
                    } else {
                        mob.setTarget(player);
                    }
                } else {
                    if (data.state == 2) {
                        if (mob.getTarget() == player) {
                            mob.setTarget(null);
                        }
                        data.lostSightTicks += 2;
                        if (data.lastKnownPos != null) {
                            mob.getNavigation().moveTo(data.lastKnownPos.x, data.lastKnownPos.y, data.lastKnownPos.z, 1.2);
                        }
                        if (data.lostSightTicks >= 16) {
                            data.state = 1;
                            data.suspicion = 85;
                            data.investigateTicks = 80;
                        }
                    } else if (data.state == 1) {
                        if (data.lastKnownPos != null && mob.distanceToSqr(data.lastKnownPos) > 2.5) {
                            mob.getNavigation().moveTo(data.lastKnownPos.x, data.lastKnownPos.y, data.lastKnownPos.z, 1.2);
                        }
                        if (data.investigateTicks > 0) {
                            data.investigateTicks -= 2;
                            if (data.lastKnownPos != null && mob.distanceToSqr(data.lastKnownPos) <= 4.0) {
                                data.investigateTicks = 0;
                            }
                        } else {
                            data.suspicion -= 4;
                            if (data.suspicion <= 0) {
                                data.suspicion = 0;
                                data.state = 0;
                                data.lastKnownPos = null;
                            }
                        }
                    }
                }

                if (data.state > 0 || data.suspicion > 0) {
                    arcs.add(new DetectionArcData(mob.getId(), mob.getX(), mob.getZ(), data.suspicion, data.state));
                }
            }
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncDetectionPacket(arcs));
        }
    }

    @SubscribeEvent
    public void onBackstab(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player)) return;
        if (!(event.getEntity() instanceof Mob target)) return;
        if (target.level().isClientSide()) return;
        if (isPureVanillaMob(target)) return;

        if (isConditionalNeutralMob(target)) {
            if (target instanceof TamableAnimal tame && tame.isTame()) return;
            if (target instanceof Bee || target instanceof ZombifiedPiglin || target instanceof Wolf
                    || target instanceof Dolphin || target instanceof PolarBear || target instanceof AbstractPiglin) {
                provokePack(target, player, 32.0, 600L);
            } else {
                provokeMob(target, player, 600L);
            }
            return;
        }

        if (!(target instanceof Enemy)) return;

        MobStealthData data = getMobData(target, player);
        boolean undetected = (data.state < 2);
        boolean behind = !isWithinVisionCone(target, player);

        if (!event.getSource().isIndirect() && undetected && behind) {
            event.setAmount(event.getAmount() * 3.0F);
            player.level().playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 1.2F);
        }

        data.state = 2;
        data.suspicion = 100;
        data.lastKnownPos = player.position();
        data.lostSightTicks = 0;
        target.getLookControl().setLookAt(player, 180.0F, 180.0F);
        target.setTarget(player);
    }

    private static class MobStealthData {
        int state = 0;
        int suspicion = 0;
        int lostSightTicks = 0;
        int investigateTicks = 0;
        Vec3 lastKnownPos = null;
    }

    public static class DetectionArcData {
        public final int mobId;
        public final double x;
        public final double z;
        public final int suspicion;
        public final int state;

        public DetectionArcData(int mobId, double x, double z, int suspicion, int state) {
            this.mobId = mobId;
            this.x = x;
            this.z = z;
            this.suspicion = suspicion;
            this.state = state;
        }
    }

    public static class CrawlPacket {
        private final boolean crawling;

        public CrawlPacket(boolean crawling) {
            this.crawling = crawling;
        }

        public static void encode(CrawlPacket msg, FriendlyByteBuf buf) {
            buf.writeBoolean(msg.crawling);
        }

        public static CrawlPacket decode(FriendlyByteBuf buf) {
            return new CrawlPacket(buf.readBoolean());
        }

        public static void handle(CrawlPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer sender = ctx.get().getSender();
                if (sender != null) {
                    CRAWLING_PLAYERS.put(sender.getUUID(), msg.crawling);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static class GunshotPacket {
        public GunshotPacket() {}

        public static void encode(GunshotPacket msg, FriendlyByteBuf buf) {}

        public static GunshotPacket decode(FriendlyByteBuf buf) {
            return new GunshotPacket();
        }

        public static void handle(GunshotPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer sender = ctx.get().getSender();
                if (sender != null) {
                    handleServerGunshot(sender);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static class SyncDetectionPacket {
        private final List<DetectionArcData> arcs;

        public SyncDetectionPacket(List<DetectionArcData> arcs) {
            this.arcs = arcs;
        }

        public static void encode(SyncDetectionPacket msg, FriendlyByteBuf buf) {
            buf.writeInt(msg.arcs.size());
            for (DetectionArcData arc : msg.arcs) {
                buf.writeInt(arc.mobId);
                buf.writeDouble(arc.x);
                buf.writeDouble(arc.z);
                buf.writeInt(arc.suspicion);
                buf.writeInt(arc.state);
            }
        }

        public static SyncDetectionPacket decode(FriendlyByteBuf buf) {
            int size = buf.readInt();
            List<DetectionArcData> list = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                list.add(new DetectionArcData(buf.readInt(), buf.readDouble(), buf.readDouble(), buf.readInt(), buf.readInt()));
            }
            return new SyncDetectionPacket(list);
        }

        public static void handle(SyncDetectionPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                CLIENT_ARCS.clear();
                CLIENT_ARCS.addAll(msg.arcs);
                CLIENT_MOB_STATE.clear();
                for (DetectionArcData arc : msg.arcs) {
                    CLIENT_MOB_STATE.put(arc.mobId, arc.state);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static class StealthConfigScreen extends Screen {
        private final Screen parent;

        public StealthConfigScreen(Screen parent) {
            super(Component.literal("Настройки Far Cry Stealth"));
            this.parent = parent;
        }

        private Component getVisionButtonText() {
            return Component.literal("Видимость конуса обзора мобов: ")
                    .append(CLIENT_DEBUG_VISION
                            ? Component.literal("ВКЛ").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                            : Component.literal("ВЫКЛ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        }

        @Override
        protected void init() {
            int centerX = this.width / 2;
            int centerY = this.height / 2;
            this.addRenderableWidget(Button.builder(getVisionButtonText(), btn -> {
                CLIENT_DEBUG_VISION = !CLIENT_DEBUG_VISION;
                btn.setMessage(getVisionButtonText());
            }).bounds(centerX - 130, centerY - 15, 260, 20).build());

            this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, btn -> {
                if (this.minecraft != null) {
                    this.minecraft.setScreen(this.parent);
                }
            }).bounds(centerX - 100, centerY + 25, 200, 20).build());
        }

        @Override
        public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
            this.renderBackground(guiGraphics);
            guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 45, 0xFFFFFF);
            super.render(guiGraphics, mouseX, mouseY, partialTick);
        }
    }

    public static class ClientEvents {
        public static final KeyMapping CRAWL_KEY = new KeyMapping("key.farcry_stealth.crawl", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, "key.categories.movement");
        private static long lastGunshotSentMs = 0L;

        public static void registerKeys(RegisterKeyMappingsEvent event) {
            event.register(CRAWL_KEY);
        }

        @SubscribeEvent
        public static void onClientPlaySound(PlaySoundEvent event) {
            if (event.getSound() == null) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) return;

            ResourceLocation loc = event.getSound().getLocation();
            if (loc == null) return;
            String soundName = loc.toString().toLowerCase(Locale.ROOT);
            if (soundName.contains("tacz") && (soundName.contains("shoot") || soundName.contains("fire") || soundName.contains("shot"))) {
                if (soundName.contains("silence") || soundName.contains("suppress") || soundName.contains("muffler")) return;
                if (!isHoldingUnsilencedTaczGun(mc.player)) return;

                long now = System.currentTimeMillis();
                if (now - lastGunshotSentMs > 150L) {
                    lastGunshotSentMs = now;
                    Minecraft.getInstance().execute(() -> CHANNEL.sendToServer(new GunshotPacket()));
                }
            }
        }

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            while (CRAWL_KEY.consumeClick()) {
                CLIENT_IS_CRAWLING = !CLIENT_IS_CRAWLING;
                CHANNEL.sendToServer(new CrawlPacket(CLIENT_IS_CRAWLING));
            }
        }

        @SubscribeEvent
        public static void onRenderLivingPost(RenderLivingEvent.Post event) {
            if (!(event.getEntity() instanceof Mob mob) || !mob.isAlive()) return;
            Integer state = CLIENT_MOB_STATE.get(mob.getId());
            if (state == null || state == 0) return;

            PoseStack poseStack = event.getPoseStack();
            poseStack.pushPose();
            poseStack.translate(0.0D, mob.getBbHeight() + 0.65D, 0.0D);
            poseStack.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
            poseStack.scale(-0.045F, -0.045F, 0.045F);

            Component symbol = state == 2
                    ? Component.literal("!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                    : Component.literal("?").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD);

            Font font = Minecraft.getInstance().font;
            float x = -font.width(symbol) / 2.0F;
            font.drawInBatch(symbol, x, 0, 0xFFFFFF, false, poseStack.last().pose(), event.getMultiBufferSource(), Font.DisplayMode.NORMAL, 0, event.getPackedLight());
            poseStack.popPose();
        }

        @SubscribeEvent
        public static void onRenderWorldLast(RenderLevelStageEvent event) {
            if (!CLIENT_DEBUG_VISION || event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) return;

            Vec3 cam = event.getCamera().getPosition();
            PoseStack poseStack = event.getPoseStack();
            poseStack.pushPose();
            poseStack.translate(-cam.x, -cam.y, -cam.z);

            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableDepthTest();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);

            Tesselator tesselator = Tesselator.getInstance();
            BufferBuilder buffer = tesselator.getBuilder();
            Matrix4f matrix = poseStack.last().pose();
            float partialTick = event.getPartialTick();

            buffer.begin(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
            for (Entity entity : mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(32.0))) {
                if (!(entity instanceof Mob mob) || !(mob instanceof Enemy) || !mob.isAlive()) continue;
                if (isPureVanillaMob(mob) || isConditionalNeutralMob(mob)) continue;

                double range = mob.getAttributeValue(Attributes.FOLLOW_RANGE);
                float headYaw = Mth.rotLerp(partialTick, mob.yHeadRotO, mob.yHeadRot);
                float yaw = headYaw * Mth.DEG_TO_RAD;
                float halfAngle = 65.0F * Mth.DEG_TO_RAD;

                double x0 = mob.getX();
                double y0 = mob.getY() + 0.15;
                double z0 = mob.getZ();
                int segments = 16;

                for (int i = 0; i <= segments; i++) {
                    float a = yaw - halfAngle + (2.0F * halfAngle * i / segments);
                    double x1 = x0 - Math.sin(a) * range;
                    double z1 = z0 + Math.cos(a) * range;

                    if (i == 0 || i == segments) {
                        buffer.vertex(matrix, (float) x0, (float) y0, (float) z0).color(0.2F, 1.0F, 0.2F, 0.85F).endVertex();
                        buffer.vertex(matrix, (float) x1, (float) y0, (float) z1).color(0.2F, 1.0F, 0.2F, 0.85F).endVertex();
                    }
                    if (i > 0) {
                        float prevA = yaw - halfAngle + (2.0F * halfAngle * (i - 1) / segments);
                        double px = x0 - Math.sin(prevA) * range;
                        double pz = z0 + Math.cos(prevA) * range;
                        buffer.vertex(matrix, (float) px, (float) y0, (float) pz).color(0.2F, 1.0F, 0.2F, 0.85F).endVertex();
                        buffer.vertex(matrix, (float) x1, (float) y0, (float) z1).color(0.2F, 1.0F, 0.2F, 0.85F).endVertex();
                    }
                }
            }
            tesselator.end();
            RenderSystem.enableDepthTest();
            RenderSystem.disableBlend();
            poseStack.popPose();
        }

        @SubscribeEvent
        public static void onRenderGui(RegisterGuiOverlaysEvent event) {
            event.registerAbove(VanillaGuiOverlay.CROSSHAIR.id(), "farcry_arc_hud", (gui, guiGraphics, partialTick, screenWidth, screenHeight) -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player == null || mc.options.hideGui) return;

                int cx = screenWidth / 2;
                int cy = screenHeight / 2;

                if (mc.player.isCrouching() || CLIENT_IS_CRAWLING) {
                    String text = isPlayerInGrass(mc.player) ? "[ СКРЫТ В ТРАВЕ ]" : "[ СКРЫТ ]";
                    guiGraphics.drawCenteredString(mc.font, Component.literal(text).withStyle(ChatFormatting.GREEN), cx, cy + 28, 0x55FF55);
                }

                if (CLIENT_ARCS.isEmpty()) return;

                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                RenderSystem.setShader(GameRenderer::getPositionColorShader);

                Tesselator tesselator = Tesselator.getInstance();
                BufferBuilder buffer = tesselator.getBuilder();

                for (DetectionArcData arc : CLIENT_ARCS) {
                    Entity mobEntity = mc.level != null ? mc.level.getEntity(arc.mobId) : null;
                    if (mobEntity != null && !mobEntity.isAlive()) continue;

                    double dx = arc.x - mc.player.getX();
                    double dz = arc.z - mc.player.getZ();
                    double worldAngle = Math.toDegrees(Math.atan2(-dx, dz));
                    double relAngle = Mth.wrapDegrees(worldAngle - mc.player.getYRot());

                    PoseStack poseStack = guiGraphics.pose();
                    poseStack.pushPose();
                    poseStack.translate(cx, cy, 0);
                    poseStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees((float) relAngle));

                    Matrix4f mat = poseStack.last().pose();
                    float radius = 36.0F;
                    float thickness = 4.0F;
                    float maxHalfSpan = 38.0F * Mth.DEG_TO_RAD;
                    float fillRatio = Mth.clamp(arc.suspicion / 100.0F, 0.05F, 1.0F);
                    float currentHalfSpan = maxHalfSpan * fillRatio;

                    float r = 1.0F, g = 1.0F, b = 1.0F, a = 0.85F;
                    if (arc.state == 2) {
                        r = 1.0F; g = 0.2F; b = 0.2F; a = 0.95F;
                    } else if (arc.suspicion >= 50) {
                        r = 1.0F; g = 0.85F; b = 0.2F; a = 0.9F;
                    }

                    drawArcStrip(buffer, tesselator, mat, radius, thickness, maxHalfSpan, 1.0F, 1.0F, 1.0F, 0.22F);
                    drawArcStrip(buffer, tesselator, mat, radius, thickness, currentHalfSpan, r, g, b, a);

                    buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
                    buffer.vertex(mat, -5.0F, -radius, 0).color(r, g, b, a).endVertex();
                    buffer.vertex(mat, 5.0F, -radius, 0).color(r, g, b, a).endVertex();
                    buffer.vertex(mat, 0.0F, -(radius + 6.0F), 0).color(r, g, b, a).endVertex();
                    tesselator.end();

                    poseStack.popPose();
                }
                RenderSystem.disableBlend();
            });
        }

        private static void drawArcStrip(BufferBuilder buffer, Tesselator tesselator, Matrix4f mat, float radius, float thickness, float halfSpan, float r, float g, float b, float a) {
            int steps = 20;
            buffer.begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
            for (int i = 0; i <= steps; i++) {
                float angle = -halfSpan + (2.0F * halfSpan * i / steps);
                float sin = Mth.sin(angle);
                float cos = Mth.cos(angle);
                float xOuter = sin * (radius + thickness);
                float yOuter = -cos * (radius + thickness);
                float xInner = sin * radius;
                float yInner = -cos * radius;
                buffer.vertex(mat, xOuter, yOuter, 0).color(r, g, b, a).endVertex();
                buffer.vertex(mat, xInner, yInner, 0).color(r, g, b, a).endVertex();
            }
            tesselator.end();
        }
    }
}
