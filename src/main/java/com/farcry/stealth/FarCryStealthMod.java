package com.farcry.stealth;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.animal.horse.TraderLlama;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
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
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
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

import java.lang.reflect.Field;
import java.lang.reflect.Method;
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
    private static final Map<UUID, Boolean> CRAWLING_PLAYERS = new HashMap<>();
    private static final Map<UUID, Long> RECENT_LOUD_SOUND = new HashMap<>();
    private static final Set<String> REAL_DAMAGE_PROVOCATIONS = new HashSet<>();

    public static final Map<Integer, Integer> CLIENT_MOB_STATE = new HashMap<>();
    public static final List<DetectionArcData> CLIENT_ARCS = new ArrayList<>();
    public static boolean CLIENT_IS_CRAWLING = false;
    public static boolean CLIENT_DEBUG_VISION = false;
    public static boolean CLIENT_SHOW_VISIBILITY_INDICATOR = true;
    public static boolean CLIENT_SHOW_STEALTH_TEXT = true;
    public static boolean CLIENT_SHOW_MOB_ICONS = true;
    public static float CLIENT_INDICATOR_SCALE = 1.0F;

    public static final ForgeConfigSpec CLIENT_CONFIG_SPEC;
    public static final ForgeConfigSpec.BooleanValue CFG_DEBUG_VISION;
    public static final ForgeConfigSpec.BooleanValue CFG_SHOW_VISIBILITY_INDICATOR;
    public static final ForgeConfigSpec.BooleanValue CFG_SHOW_STEALTH_TEXT;
    public static final ForgeConfigSpec.BooleanValue CFG_SHOW_MOB_ICONS;
    public static final ForgeConfigSpec.DoubleValue CFG_INDICATOR_SCALE;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("visuals");
        CFG_DEBUG_VISION = builder
                .comment("Show mob vision cones in world")
                .define("debugVisionCone", false);
        CFG_SHOW_VISIBILITY_INDICATOR = builder
                .comment("Show detection arc and stealth status indicator around crosshair")
                .define("showVisibilityIndicator", true); CFG_SHOW_STEALTH_TEXT = builder.define("showStealthStatusText", true);
        CFG_SHOW_MOB_ICONS = builder
                .comment("Show ? and ! icons above mob heads")
                .define("showMobIcons", true);
        CFG_INDICATOR_SCALE = builder
                .comment("Scale of the visibility indicator around crosshair (0.5 to 2.5)")
                .defineInRange("indicatorScale", 1.0D, 0.5D, 2.5D);
        builder.pop();
        CLIENT_CONFIG_SPEC = builder.build();
    }

    private static Field LAST_HURT_BY_MOB_FIELD = null;
    private static Field LAST_HURT_BY_PLAYER_FIELD = null;
    private static boolean REFLECTION_INITIALIZED = false;

    public FarCryStealthMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        modEventBus.addListener(this::setup);
        MinecraftForge.EVENT_BUS.register(this);

        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, CLIENT_CONFIG_SPEC);

        if (FMLEnvironment.dist == Dist.CLIENT) {
            modEventBus.addListener(ClientEvents::registerKeys);
            modEventBus.addListener(ClientEvents::onRenderGui);
            modEventBus.addListener(this::onConfigLoad);
            modEventBus.addListener(this::onConfigReload);
            MinecraftForge.EVENT_BUS.register(ClientEvents.class);

            ModLoadingContext.get().registerExtensionPoint(
                    ConfigScreenHandler.ConfigScreenFactory.class,
                    () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new StealthConfigScreen(parent))
            );
        }
    }

    private void onConfigLoad(final net.minecraftforge.fml.event.config.ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == CLIENT_CONFIG_SPEC) {
            syncConfigToFields();
        }
    }

    private void onConfigReload(final net.minecraftforge.fml.event.config.ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == CLIENT_CONFIG_SPEC) {
            syncConfigToFields();
        }
    }

    public static void syncConfigToFields() {
        CLIENT_DEBUG_VISION = CFG_DEBUG_VISION.get();
        CLIENT_SHOW_VISIBILITY_INDICATOR = CFG_SHOW_VISIBILITY_INDICATOR.get();
        CLIENT_SHOW_STEALTH_TEXT = CFG_SHOW_STEALTH_TEXT.get();
        CLIENT_SHOW_MOB_ICONS = CFG_SHOW_MOB_ICONS.get();
        CLIENT_INDICATOR_SCALE = CFG_INDICATOR_SCALE.get().floatValue();
    }

    public static void saveFieldsToConfig() {
        CFG_DEBUG_VISION.set(CLIENT_DEBUG_VISION);
        CFG_SHOW_VISIBILITY_INDICATOR.set(CLIENT_SHOW_VISIBILITY_INDICATOR);
        CFG_SHOW_STEALTH_TEXT.set(CLIENT_SHOW_STEALTH_TEXT);
        CFG_SHOW_MOB_ICONS.set(CLIENT_SHOW_MOB_ICONS);
        CFG_INDICATOR_SCALE.set((double) Mth.clamp(CLIENT_INDICATOR_SCALE, 0.5F, 2.5F));
        CLIENT_CONFIG_SPEC.save();
    }

    public static String tr(String ru, String en) { var l = Minecraft.getInstance().getLanguageManager().getSelected(); return (l != null && l.toLowerCase(Locale.ROOT).startsWith("ru")) ? ru : en; }
    private void setup(final FMLCommonSetupEvent event) {
        int id = 0;
        CHANNEL.registerMessage(id++, CrawlPacket.class, CrawlPacket::encode, CrawlPacket::decode, CrawlPacket::handle);
        CHANNEL.registerMessage(id++, SyncDetectionPacket.class, SyncDetectionPacket::encode, SyncDetectionPacket::decode, SyncDetectionPacket::handle);
        CHANNEL.registerMessage(id++, GunshotPacket.class, GunshotPacket::encode, GunshotPacket::decode, GunshotPacket::handle);
    }

    private static void initReflection() {
        if (REFLECTION_INITIALIZED) return;
        REFLECTION_INITIALIZED = true;
        for (Field f : LivingEntity.class.getDeclaredFields()) {
            if (f.getType() == LivingEntity.class) {
                f.setAccessible(true);
                if (LAST_HURT_BY_MOB_FIELD == null) {
                    LAST_HURT_BY_MOB_FIELD = f;
                }
            } else if (f.getType() == Player.class) {
                f.setAccessible(true);
                if (LAST_HURT_BY_PLAYER_FIELD == null) {
                    LAST_HURT_BY_PLAYER_FIELD = f;
                }
            }
        }
    }

    private static void clearFakeLastHurtBy(Mob mob, Player player) {
        if (isReallyProvokedByPlayer(mob, player)) return;
        initReflection();
        try {
            if (mob.getLastHurtByMob() == player) {
                if (LAST_HURT_BY_MOB_FIELD != null) {
                    LAST_HURT_BY_MOB_FIELD.set(mob, null);
                }
                if (LAST_HURT_BY_PLAYER_FIELD != null) {
                    LAST_HURT_BY_PLAYER_FIELD.set(mob, null);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static String pairKey(Mob mob, Player player) {
        return mob.getUUID() + ":" + player.getUUID();
    }

    private static boolean isReallyProvokedByPlayer(Mob mob, Player player) {
        return REAL_DAMAGE_PROVOCATIONS.contains(pairKey(mob, player));
    }

    private static MobStealthData getMobData(Mob mob, Player player) {
        return SERVER_MOB_DATA.computeIfAbsent(pairKey(mob, player), k -> new MobStealthData());
    }

    private static boolean isNautilusEntity(Mob mob) {
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(mob.getType());
        if (key == null) return false;
        String path = key.getPath().toLowerCase(Locale.ROOT);
        return path.contains("nautilus");
    }

    private static boolean isBabyBlockedFromAttacking(Mob mob) {
        if (!mob.isBaby()) return false;
        if (mob instanceof Piglin) return true;
        if (mob instanceof Wolf) return true;
        if (mob instanceof PolarBear) return true;
        if (mob instanceof Llama || mob instanceof TraderLlama) return true;
        if (mob instanceof Panda) return true;
        if (isNautilusEntity(mob)) return true;
        return false;
    }

    public static boolean isVanillaConditionalOrNeutral(Mob mob) {
        if (mob instanceof Piglin) return true;
        if (mob instanceof ZombifiedPiglin) return true;
        if (mob instanceof Bee) return true;
        if (mob instanceof Wolf) return true;
        if (mob instanceof Dolphin) return true;
        if (mob instanceof PolarBear) return true;
        if (mob instanceof EnderMan) return true;
        if (mob instanceof IronGolem) return true;
        if (mob instanceof Llama || mob instanceof TraderLlama) return true;
        if (mob instanceof Panda) return true;
        if (mob instanceof Fox) return true;
        if (mob instanceof Pufferfish) return true;
        if (mob instanceof Goat) return true;
        if (mob instanceof Warden) return true;
        if (mob instanceof NeutralMob) return true;

        if (isNautilusEntity(mob)) {
            if (mob.isVehicle()) return false;
            return true;
        }

        if (mob instanceof Spider) {
            int light = mob.level().getMaxLocalRawBrightness(mob.blockPosition());
            return light >= 12;
        }

        if (mob instanceof Drowned) {
            boolean isDeepWater = mob.isInWater() && mob.level().getBlockState(mob.blockPosition().above()).getFluidState().isSource();
            boolean isNight = !mob.level().isDay();
            return !isNight && !isDeepWater;
        }

        return false;
    }

    public static boolean isStealthEnemy(Mob mob) {
        if (!(mob instanceof Enemy)) return false;
        if (isVanillaConditionalOrNeutral(mob)) return false;
        return true;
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

        AABB neutralBox = shooter.getBoundingBox().inflate(64.0);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, neutralBox)) {
            if (isVanillaConditionalOrNeutral(mob) && !isReallyProvokedByPlayer(mob, shooter)) {
                clearFakeLastHurtBy(mob, shooter);
                clearExternalGunshotAggro(mob, shooter);
            }
        }

        double radius = 48.0;
        AABB box = new AABB(pos.x - radius, pos.y - 24, pos.z - radius, pos.x + radius, pos.y + 24, pos.z + radius);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, box)) {
            if (!mob.isAlive() || !isStealthEnemy(mob)) continue;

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
            Player nearest = null;
            if (entity instanceof Projectile proj && proj.getOwner() instanceof Player owner) {
                nearest = owner;
            } else {
                nearest = event.getLevel().getNearestPlayer(entity, 3.0);
            }
            if (nearest instanceof ServerPlayer serverPlayer) {
                RECENT_LOUD_SOUND.put(serverPlayer.getUUID(), event.getLevel().getGameTime());
                serverPlayer.server.execute(() -> handleServerGunshot(serverPlayer));
            }
        }
    }

    public static boolean isPlayerInTallGrass(Player player) {
        Level level = player.level();
        BlockPos feetPos = player.blockPosition();
        BlockPos headPos = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        return isConcealingTallBlock(level.getBlockState(feetPos))
                || isConcealingTallBlock(level.getBlockState(headPos))
                || isConcealingTallBlock(level.getBlockState(feetPos.below()));
    }

    private static boolean isConcealingTallBlock(BlockState state) {
        Block b = state.getBlock();
        return b instanceof DoublePlantBlock
                || b == Blocks.TALL_GRASS
                || b == Blocks.LARGE_FERN
                || b == Blocks.TALL_SEAGRASS
                || b == Blocks.SWEET_BERRY_BUSH
                || b == Blocks.VINE;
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

    private static boolean isCalledFromTaczGunSoundAnger() {
        for (StackTraceElement el : Thread.currentThread().getStackTrace()) {
            String cls = el.getClassName();
            if (cls.contains("GunSoundAngerEvent")) {
                return true;
            }
        }
        return false;
    }

    private static void clearExternalGunshotAggro(Mob mob, Player player) {
        if (isReallyProvokedByPlayer(mob, player)) return;
        if (mob.getTarget() == player) {
            mob.setTarget(null);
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

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID uuid = event.getEntity().getUUID();
        CRAWLING_PLAYERS.remove(uuid);
        RECENT_LOUD_SOUND.remove(uuid);
        SERVER_MOB_DATA.keySet().removeIf(k -> k.endsWith(":" + uuid));
        REAL_DAMAGE_PROVOCATIONS.removeIf(k -> k.endsWith(":" + uuid));
    }

    @SubscribeEvent
    public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        UUID uuid = event.getEntity().getUUID();
        CRAWLING_PLAYERS.remove(uuid);
        RECENT_LOUD_SOUND.remove(uuid);
        REAL_DAMAGE_PROVOCATIONS.removeIf(k -> k.endsWith(":" + uuid));
    }

    @SubscribeEvent
    public void onMobDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Mob mob && !mob.level().isClientSide()) {
            String prefix = mob.getUUID() + ":";
            SERVER_MOB_DATA.keySet().removeIf(k -> k.startsWith(prefix));
            REAL_DAMAGE_PROVOCATIONS.removeIf(k -> k.startsWith(prefix));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onTargetChangeHighest(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob)) return;
        if (mob.level().isClientSide()) return;
        if (!(event.getNewTarget() instanceof Player player)) return;

        if (isCalledFromTaczGunSoundAnger()) {
            event.setCanceled(true);
            return;
        }

        if (isBabyBlockedFromAttacking(mob)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onTargetChange(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob)) return;
        if (mob.level().isClientSide()) return;
        if (!(event.getNewTarget() instanceof Player player)) return;
        if (player.isCreative() || player.isSpectator()) return;

        if (isVanillaConditionalOrNeutral(mob)) {
            if (isBabyBlockedFromAttacking(mob)) {
                event.setCanceled(true);
                return;
            }
            if (mob instanceof IronGolem golem && golem.isPlayerCreated()) {
                event.setCanceled(true);
                return;
            }
            if (mob instanceof Wolf wolf && wolf.isTame()) {
                event.setCanceled(true);
                return;
            }
            if (mob instanceof Panda panda && !panda.isAggressive()) {
                event.setCanceled(true);
                return;
            }
            if (isReallyProvokedByPlayer(mob, player)) {
                return;
            }
            long lastLoud = RECENT_LOUD_SOUND.getOrDefault(player.getUUID(), 0L);
            if (mob.level().getGameTime() - lastLoud <= 20L) {
                clearFakeLastHurtBy(mob, player);
                event.setCanceled(true);
            }
            return;
        }

        if (!isStealthEnemy(mob)) return;

        MobStealthData data = getMobData(mob, player);
        if (data.state == 2) return;

        boolean inCone = isWithinVisionCone(mob, player);
        boolean canSee = hasDirectLineOfSight(mob, player);
        boolean isSneaking = player.isCrouching() || CRAWLING_PLAYERS.getOrDefault(player.getUUID(), false);
        boolean inTallGrass = isPlayerInTallGrass(player);
        double dist = mob.distanceTo(player);
        long lastLoud = RECENT_LOUD_SOUND.getOrDefault(player.getUUID(), 0L);

        if (mob.level().getGameTime() - lastLoud <= 100) {
            if (canSee && !(inTallGrass && isSneaking && dist > 2.5)) {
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
        if (inTallGrass && isSneaking && dist > 2.5) {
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
            long lastLoud = RECENT_LOUD_SOUND.getOrDefault(player.getUUID(), 0L);
            boolean justShot = (now - lastLoud <= 20L);

            for (Entity entity : event.level.getEntities(player, player.getBoundingBox().inflate(48.0))) {
                if (!(entity instanceof Mob mob) || !mob.isAlive()) continue;

                if (isVanillaConditionalOrNeutral(mob)) {
                    SERVER_MOB_DATA.remove(pairKey(mob, player));
                    if (isBabyBlockedFromAttacking(mob)) {
                        clearFakeLastHurtBy(mob, player);
                        clearExternalGunshotAggro(mob, player);
                    } else if (justShot && !isReallyProvokedByPlayer(mob, player)) {
                        clearFakeLastHurtBy(mob, player);
                        clearExternalGunshotAggro(mob, player);
                    } else if (isReallyProvokedByPlayer(mob, player)) {
                        boolean stillAngry = (mob.getTarget() == player)
                                || (mob instanceof NeutralMob neutral && player.getUUID().equals(neutral.getPersistentAngerTarget()))
                                || (mob.getLastHurtByMob() == player);
                        if (!stillAngry && mob instanceof AbstractPiglin piglin) {
                            try {
                                Optional<UUID> angry = piglin.getBrain().getMemory(MemoryModuleType.ANGRY_AT);
                                stillAngry = angry.isPresent() && angry.get().equals(player.getUUID());
                            } catch (Exception ignored) {
                            }
                        }
                        if (!stillAngry) {
                            REAL_DAMAGE_PROVOCATIONS.remove(pairKey(mob, player));
                        }
                    }
                    continue;
                }

                if (!isStealthEnemy(mob)) {
                    SERVER_MOB_DATA.remove(pairKey(mob, player));
                    continue;
                }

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
                boolean inTallGrass = isPlayerInTallGrass(player);
                boolean isSneaking = player.isCrouching() || isCrawling;

                double effectiveRange = followRange;
                if (inTallGrass && isSneaking) {
                    effectiveRange = 2.5;
                } else if (inTallGrass || isCrawling) {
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
                        int speed = (inTallGrass && isSneaking) ? 10 : (dist < 6.0 ? 25 : 12);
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

    private static Player resolveAttackerPlayer(DamageSource source, LivingEntity target) {
        Entity sourceEntity = source.getEntity();
        if (sourceEntity instanceof Player p) return p;

        Entity directEntity = source.getDirectEntity();
        if (directEntity instanceof Player p) return p;
        if (directEntity instanceof Projectile proj && proj.getOwner() instanceof Player p) return p;

        if (directEntity != null) {
            ResourceLocation typeKey = ForgeRegistries.ENTITY_TYPES.getKey(directEntity.getType());
            if (typeKey != null && typeKey.toString().toLowerCase(Locale.ROOT).contains("bullet")) {
                UUID bestPlayer = null;
                long bestTime = 0L;
                long now = target.level().getGameTime();
                for (Map.Entry<UUID, Long> entry : RECENT_LOUD_SOUND.entrySet()) {
                    if (now - entry.getValue() <= 60L && entry.getValue() > bestTime) {
                        bestTime = entry.getValue();
                        bestPlayer = entry.getKey();
                    }
                }
                if (bestPlayer != null) {
                    return target.level().getPlayerByUUID(bestPlayer);
                }
            }
        }
        return null;
    }

    private static boolean isSamePackSpecies(Mob target, Mob ally) {
        if (ally.getClass() == target.getClass()) return true;
        if (target instanceof AbstractPiglin && ally instanceof AbstractPiglin) return true;
        return false;
    }

    private static void triggerVanillaPiglinAnger(AbstractPiglin piglin, Player attacker) {
        piglin.getBrain().eraseMemory(MemoryModuleType.ADMIRING_ITEM);
        piglin.getBrain().eraseMemory(MemoryModuleType.ADMIRING_DISABLED);
        piglin.getBrain().eraseMemory(MemoryModuleType.CELEBRATE_LOCATION);
        piglin.getBrain().setMemoryWithExpiry(MemoryModuleType.ANGRY_AT, attacker.getUUID(), 600L);
        piglin.getBrain().setMemoryWithExpiry(MemoryModuleType.ATTACK_TARGET, attacker, 600L);
        piglin.setTarget(attacker);
        try {
            for (Method m : PiglinAi.class.getDeclaredMethods()) {
                Class<?>[] params = m.getParameterTypes();
                if (params.length == 2 && AbstractPiglin.class.isAssignableFrom(params[0]) && LivingEntity.class.isAssignableFrom(params[1])) {
                    m.setAccessible(true);
                    m.invoke(null, piglin, attacker);
                    break;
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void provokeSpecificMob(Mob mob, Player attacker) {
        if (!mob.isAlive() || isBabyBlockedFromAttacking(mob)) return;
        if (mob instanceof IronGolem golem && golem.isPlayerCreated()) return;
        if (mob instanceof Wolf wolf && wolf.isTame()) return;
        if (mob instanceof Panda panda && !panda.isAggressive()) return;

        REAL_DAMAGE_PROVOCATIONS.add(pairKey(mob, attacker));

        if (mob instanceof AbstractPiglin piglin) {
            triggerVanillaPiglinAnger(piglin, attacker);
        } else if (mob instanceof NeutralMob neutral) {
            neutral.setPersistentAngerTarget(attacker.getUUID());
            neutral.startPersistentAngerTimer();
            mob.setTarget(attacker);
        } else {
            mob.setTarget(attacker);
        }
    }

    private static void provokeMobAndPack(Mob target, Player attacker) {
        if (attacker == null || attacker.isCreative() || attacker.isSpectator()) return;
        if (!isVanillaConditionalOrNeutral(target)) return;

        double alertRadius = 0.0;
        int maxHelpers = Integer.MAX_VALUE;
        boolean checkLineOfSight = true;

        if (target instanceof AbstractPiglin) {
            alertRadius = 16.0;
        } else if (target instanceof ZombifiedPiglin) {
            alertRadius = 32.0;
        } else if (target instanceof Bee) {
            alertRadius = 22.0;
        } else if (target instanceof Wolf wolf) {
            if (!wolf.isTame()) {
                alertRadius = 16.0;
            }
        } else if (target instanceof Dolphin) {
            alertRadius = 24.0;
        } else if (target instanceof PolarBear) {
            if (target.isBaby()) {
                alertRadius = 41.0;
            } else {
                alertRadius = 16.0;
                maxHelpers = 2;
            }
        } else if (target instanceof EnderMan
                || target instanceof IronGolem
                || target instanceof Llama
                || target instanceof TraderLlama
                || target instanceof Panda
                || target instanceof Fox
                || target instanceof Pufferfish
                || target instanceof Goat
                || target instanceof Spider
                || target instanceof Drowned
                || isNautilusEntity(target)) {
            alertRadius = 0.0;
        }

        provokeSpecificMob(target, attacker);

        if (alertRadius > 0.0) {
            AABB searchBox = (target instanceof ZombifiedPiglin)
                    ? target.getBoundingBox().inflate(32.0, 10.0, 32.0)
                    : target.getBoundingBox().inflate(alertRadius);

            List<Mob> allies = target.level().getEntitiesOfClass(Mob.class, searchBox);
            allies.sort(Comparator.comparingDouble(m -> m.distanceToSqr(target)));

            int helpersAlerted = 0;
            for (Mob ally : allies) {
                if (ally == target || !ally.isAlive()) continue;
                if (isBabyBlockedFromAttacking(ally)) continue;
                if (!isSamePackSpecies(target, ally)) continue;
                if (ally instanceof Wolf w && w.isTame()) continue;
                if (checkLineOfSight && !hasDirectLineOfSight(ally, target) && !hasDirectLineOfSight(ally, attacker)) continue;

                provokeSpecificMob(ally, attacker);
                helpersAlerted++;
                if (helpersAlerted >= maxHelpers) break;
            }
        }
    }

    private static void handleIndirectProvocations(LivingEntity victim, Player attacker) {
        if (attacker == null || attacker.isCreative() || attacker.isSpectator()) return;

        if (victim instanceof Villager) {
            for (IronGolem golem : victim.level().getEntitiesOfClass(IronGolem.class, victim.getBoundingBox().inflate(24.0))) {
                if (golem.isAlive() && !golem.isPlayerCreated()) {
                    provokeSpecificMob(golem, attacker);
                }
            }
        }

        if (victim instanceof WanderingTrader) {
            for (TraderLlama llama : victim.level().getEntitiesOfClass(TraderLlama.class, victim.getBoundingBox().inflate(16.0))) {
                if (llama.isAlive() && !llama.isBaby()) {
                    provokeSpecificMob(llama, attacker);
                }
            }
        }

        if (victim instanceof Player trustedPlayer) {
            Entity offender = attacker;
            for (Fox fox : trustedPlayer.level().getEntitiesOfClass(Fox.class, trustedPlayer.getBoundingBox().inflate(16.0))) {
                if (fox.isAlive() && offender != trustedPlayer) {
                    fox.setTarget(trustedPlayer);
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onAnyLivingAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        Player attacker = resolveAttackerPlayer(event.getSource(), victim);
        if (attacker == null) return;

        if (victim instanceof Mob target) {
            provokeMobAndPack(target, attacker);
        }
        handleIndirectProvocations(victim, attacker);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onAnyLivingHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        Player attacker = resolveAttackerPlayer(event.getSource(), victim);
        if (attacker == null) return;

        if (victim instanceof Mob target) {
            provokeMobAndPack(target, attacker);
        }
        handleIndirectProvocations(victim, attacker);
    }

    @SubscribeEvent
    public void onBackstab(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player)) return;
        if (!(event.getEntity() instanceof Mob target)) return;
        if (target.level().isClientSide()) return;

        if (!isStealthEnemy(target)) return;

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
        private static final float MIN_SCALE = 0.5F;
        private static final float MAX_SCALE = 2.5F;

        public StealthConfigScreen(Screen parent) {
            super(Component.literal(tr("Настройки Far Cry Stealth", "Far Cry Stealth Settings")));
            this.parent = parent;
        }

        private Component getToggleText(String label, boolean enabled) {
            return Component.literal(label + ": ")
                    .append(enabled
                            ? Component.literal(tr("ВКЛ", "ON")).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                            : Component.literal(tr("ВЫКЛ", "OFF")).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        }

        private Component getVisionButtonText() {
            return getToggleText(tr("Конус обзора мобов", "Mob Vision Cones"), CLIENT_DEBUG_VISION);
        }

        private Component getIndicatorButtonText() {
            return getToggleText(tr("Индикатор видимости", "Visibility Indicator"), CLIENT_SHOW_VISIBILITY_INDICATOR);
        }

        private Component getStealthTextButtonText() { return getToggleText(tr("Надпись [ СКРЫТ ]", "[ HIDDEN ] Text"), CLIENT_SHOW_STEALTH_TEXT); }
        private Component getMobIconsButtonText() {
            return getToggleText(tr("Значки (? / !) над мобами", "Mob (? / !) Icons"), CLIENT_SHOW_MOB_ICONS);
        }

        private static Component getScaleLabel(float scale) {
            int percent = Math.round(scale * 100.0F);
            return Component.literal(tr("Масштаб индикатора: ", "Indicator Scale: ") + percent + "% (" + String.format(Locale.ROOT, "%.2fx", scale) + ")");
        }

        private class IndicatorScaleSlider extends AbstractSliderButton {
            public IndicatorScaleSlider(int x, int y, int width, int height, float currentScale) {
                super(x, y, width, height, getScaleLabel(currentScale),
                        Mth.clamp((currentScale - MIN_SCALE) / (MAX_SCALE - MIN_SCALE), 0.0F, 1.0F));
                this.updateMessage();
            }

            @Override
            protected void updateMessage() {
                float scale = getScaleFromValue();
                this.setMessage(getScaleLabel(scale));
            }

            @Override
            protected void applyValue() {
                CLIENT_INDICATOR_SCALE = getScaleFromValue();
                saveFieldsToConfig();
            }

            public void setFromScale(float scale) {
                float clamped = Mth.clamp(scale, MIN_SCALE, MAX_SCALE);
                this.value = (clamped - MIN_SCALE) / (MAX_SCALE - MIN_SCALE);
                CLIENT_INDICATOR_SCALE = getScaleFromValue();
                this.updateMessage();
                saveFieldsToConfig();
            }

            private float getScaleFromValue() {
                float raw = MIN_SCALE + (float) this.value * (MAX_SCALE - MIN_SCALE);
                return Math.round(raw * 20.0F) / 20.0F;
            }
        }

        @Override
        protected void init() {
            syncConfigToFields();
            int centerX = this.width / 2;
            int startY = this.height / 2 - 82;
            int btnWidth = 260;
            int btnHeight = 20;
            int stepY = 26;

            this.addRenderableWidget(Button.builder(getIndicatorButtonText(), btn -> {
                CLIENT_SHOW_VISIBILITY_INDICATOR = !CLIENT_SHOW_VISIBILITY_INDICATOR;
                btn.setMessage(getIndicatorButtonText());
                saveFieldsToConfig();
            }).bounds(centerX - btnWidth / 2, startY, btnWidth, btnHeight).build());

            int sliderY = startY + stepY;
            int arrowWidth = 22;
            int gap = 4;
            int sliderWidth = btnWidth - (arrowWidth * 2) - (gap * 2);

            IndicatorScaleSlider scaleSlider = new IndicatorScaleSlider(
                    centerX - btnWidth / 2 + arrowWidth + gap,
                    sliderY,
                    sliderWidth,
                    btnHeight,
                    CLIENT_INDICATOR_SCALE
            );

            this.addRenderableWidget(Button.builder(Component.literal("◀"), btn -> {
                scaleSlider.setFromScale(CLIENT_INDICATOR_SCALE - 0.05F);
            }).bounds(centerX - btnWidth / 2, sliderY, arrowWidth, btnHeight).build());

            this.addRenderableWidget(scaleSlider);

            this.addRenderableWidget(Button.builder(Component.literal("▶"), btn -> {
                scaleSlider.setFromScale(CLIENT_INDICATOR_SCALE + 0.05F);
            }).bounds(centerX + btnWidth / 2 - arrowWidth, sliderY, arrowWidth, btnHeight).build());

            this.addRenderableWidget(Button.builder(getStealthTextButtonText(), btn -> { CLIENT_SHOW_STEALTH_TEXT = !CLIENT_SHOW_STEALTH_TEXT; btn.setMessage(getStealthTextButtonText()); saveFieldsToConfig(); }).bounds(centerX - btnWidth / 2, startY + stepY * 3, btnWidth, btnHeight).build());
            this.addRenderableWidget(Button.builder(getMobIconsButtonText(), btn -> {
                CLIENT_SHOW_MOB_ICONS = !CLIENT_SHOW_MOB_ICONS;
                btn.setMessage(getMobIconsButtonText());
                saveFieldsToConfig();
            }).bounds(centerX - btnWidth / 2, startY + stepY * 3, btnWidth, btnHeight).build());

            this.addRenderableWidget(Button.builder(getVisionButtonText(), btn -> {
                CLIENT_DEBUG_VISION = !CLIENT_DEBUG_VISION;
                btn.setMessage(getVisionButtonText());
                saveFieldsToConfig();
            }).bounds(centerX - btnWidth / 2, startY + stepY * 4, btnWidth, btnHeight).build());

            this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, btn -> {
                saveFieldsToConfig();
                if (this.minecraft != null) {
                    this.minecraft.setScreen(this.parent);
                }
            }).bounds(centerX - 100, startY + stepY * 5 + 10, 200, btnHeight).build());
        }

        @Override
        public void onClose() {
            saveFieldsToConfig();
            super.onClose();
        }

        @Override
        public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
            this.renderBackground(guiGraphics);
            guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 106, 0xFFFFFF);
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
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || !mc.player.isAlive()) {
                CLIENT_IS_CRAWLING = false;
                return;
            }
            while (CRAWL_KEY.consumeClick()) {
                CLIENT_IS_CRAWLING = !CLIENT_IS_CRAWLING;
                CHANNEL.sendToServer(new CrawlPacket(CLIENT_IS_CRAWLING));
            }
        }

        @SubscribeEvent
        public static void onRenderLivingPost(RenderLivingEvent.Post event) {
            if (!CLIENT_SHOW_MOB_ICONS) return;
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
                if (!(entity instanceof Mob mob) || !mob.isAlive() || !isStealthEnemy(mob)) continue;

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
                if (!CLIENT_SHOW_VISIBILITY_INDICATOR && !CLIENT_SHOW_STEALTH_TEXT) return;
                Minecraft mc = Minecraft.getInstance();
                if (mc.player == null || mc.options.hideGui) return;

                int cx = screenWidth / 2;
                int cy = screenHeight / 2;
                float scale = Mth.clamp(CLIENT_INDICATOR_SCALE, 0.5F, 2.5F);

                boolean isSpotted = CLIENT_MOB_STATE.containsValue(2);
                if (CLIENT_SHOW_STEALTH_TEXT && !isSpotted && (mc.player.isCrouching() || CLIENT_IS_CRAWLING)) {
                    String text = isPlayerInTallGrass(mc.player) ? tr("[ СКРЫТ В ТРАВЕ ]", "[ HIDDEN IN GRASS ]") : tr("[ СКРЫТ ]", "[ HIDDEN ]");
                    PoseStack textPose = guiGraphics.pose();
                    textPose.pushPose();
                    textPose.translate(cx, cy + 28.0F * scale, 0.0F);
                    textPose.scale(scale, scale, 1.0F);
                    guiGraphics.drawCenteredString(mc.font, Component.literal(text).withStyle(ChatFormatting.GREEN), 0, 0, 0x55FF55);
                    textPose.popPose();
                }

                if (!CLIENT_SHOW_VISIBILITY_INDICATOR || CLIENT_ARCS.isEmpty()) return;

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
                    poseStack.scale(scale, scale, 1.0F);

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
