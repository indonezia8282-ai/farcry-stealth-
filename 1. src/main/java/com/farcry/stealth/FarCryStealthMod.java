package com.farcry.stealth;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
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

    private static final Map<UUID, MobStealthData> SERVER_MOB_DATA = new HashMap<>();
    private static final Map<UUID, Boolean> CRAWLING_PLAYERS = new HashMap<>();

    public static final Map<Integer, Integer> CLIENT_MOB_STATE = new HashMap<>();
    public static int CLIENT_HUD_STATE = 0;
    public static boolean CLIENT_IS_CRAWLING = false;

    public FarCryStealthMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        modEventBus.addListener(this::setup);
        MinecraftForge.EVENT_BUS.register(this);

        if (FMLEnvironment.dist == Dist.CLIENT) {
            modEventBus.addListener(ClientEvents::registerKeys);
            modEventBus.addListener(ClientEvents::registerOverlays);
            MinecraftForge.EVENT_BUS.register(ClientEvents.class);
        }
    }

    private void setup(final FMLCommonSetupEvent event) {
        int id = 0;
        CHANNEL.registerMessage(id++, CrawlPacket.class, CrawlPacket::encode, CrawlPacket::decode, CrawlPacket::handle);
        CHANNEL.registerMessage(id++, SyncIndicatorPacket.class, SyncIndicatorPacket::encode, SyncIndicatorPacket::decode, SyncIndicatorPacket::handle);
    }

    public static boolean isPlayerInGrass(Player player) {
        Level level = player.level();
        BlockPos feetPos = player.blockPosition();
        BlockPos headPos = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        return isConcealingBlock(level.getBlockState(feetPos)) || isConcealingBlock(level.getBlockState(headPos));
    }

    private static boolean isConcealingBlock(BlockState state) {
        Block b = state.getBlock();
        return b instanceof TallGrassBlock || b instanceof DoublePlantBlock ||
               b == Blocks.GRASS || b == Blocks.TALL_GRASS || b == Blocks.FERN || b == Blocks.LARGE_FERN ||
               b == Blocks.SWEET_BERRY_BUSH || b == Blocks.VINE;
    }

    public static boolean isWithinVisionCone(Mob mob, Entity target) {
        Vec3 mobLook = mob.getLookAngle();
        Vec3 mobLookFlat = new Vec3(mobLook.x, 0, mobLook.z).normalize();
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

    @SubscribeEvent
    public void onTargetChange(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob instanceof Enemy)) return;
        if (!(event.getNewTarget() instanceof Player player)) return;
        if (player.isCreative() || player.isSpectator()) return;

        MobStealthData data = SERVER_MOB_DATA.computeIfAbsent(mob.getUUID(), k -> new MobStealthData());
        if (data.state == 2 && hasDirectLineOfSight(mob, player)) return;

        boolean inCone = isWithinVisionCone(mob, player);
        boolean canSee = hasDirectLineOfSight(mob, player);
        boolean hiddenInGrass = isPlayerInGrass(player) && (player.isCrouching() || CRAWLING_PLAYERS.getOrDefault(player.getUUID(), false));
        double dist = mob.distanceTo(player);

        if (hiddenInGrass && dist > 3.0) {
            event.setCanceled(true);
            return;
        }

        if (!inCone || !canSee) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.level.isClientSide) return;
        if (event.level.getGameTime() % 4 != 0) return;

        for (ServerPlayer player : event.level.getServer().getPlayerList().getPlayers()) {
            if (player.level() != event.level) continue;
            int maxHudState = 0;

            for (Entity entity : event.level.getEntities(player, player.getBoundingBox().inflate(48.0))) {
                if (!(entity instanceof Mob mob) || !(mob instanceof Enemy)) continue;

                MobStealthData data = SERVER_MOB_DATA.computeIfAbsent(mob.getUUID(), k -> new MobStealthData());
                double followRange = mob.getAttributeValue(Attributes.FOLLOW_RANGE);
                double dist = mob.distanceTo(player);

                boolean isCrawling = CRAWLING_PLAYERS.getOrDefault(player.getUUID(), false);
                boolean inGrass = isPlayerInGrass(player);
                boolean isSneaking = player.isCrouching() || isCrawling;

                double effectiveRange = followRange;
                if (inGrass && isSneaking) {
                    effectiveRange = 3.0;
                } else if (inGrass || isCrawling) {
                    effectiveRange *= 0.45;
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

                    if (data.state < 2) {
                        int speed = dist < 6.0 ? 50 : 25;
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
                        data.lostSightTicks += 4;
                        if (data.lostSightTicks >= 20) {
                            mob.setTarget(null);
                            data.state = 1;
                            data.suspicion = 80;
                            if (data.lastKnownPos != null) {
                                mob.getNavigation().moveTo(data.lastKnownPos.x, data.lastKnownPos.y, data.lastKnownPos.z, 1.15);
                            }
                        }
                    } else if (data.state == 1) {
                        if (data.lastKnownPos != null && mob.distanceToSqr(data.lastKnownPos) > 2.5) {
                            mob.getNavigation().moveTo(data.lastKnownPos.x, data.lastKnownPos.y, data.lastKnownPos.z, 1.0);
                        }
                        data.suspicion -= 8;
                        if (data.suspicion <= 0) {
                            data.suspicion = 0;
                            data.state = 0;
                            data.lastKnownPos = null;
                        }
                    }
                }

                if (data.state > maxHudState) {
                    maxHudState = data.state;
                }

                if (data.lastSentState != data.state) {
                    data.lastSentState = data.state;
                    CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncIndicatorPacket(mob.getId(), data.state, maxHudState));
                }
            }

            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncIndicatorPacket(-1, 0, maxHudState));
        }
    }
    @SubscribeEvent
    public void onBackstab(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player)) return;
        if (!(event.getEntity() instanceof Mob target)) return;
        if (event.getSource().isIndirect()) return;

        MobStealthData data = SERVER_MOB_DATA.get(target.getUUID());
        boolean undetected = (data == null || data.state < 2);
        boolean behind = !isWithinVisionCone(target, player);

        if (undetected && behind) {
            event.setAmount(event.getAmount() * 3.0F);
            player.level().playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 1.2F);
        }
    }

    private static class MobStealthData {
        int state = 0;
        int suspicion = 0;
        int lostSightTicks = 0;
        int lastSentState = -1;
        Vec3 lastKnownPos = null;
    }

    public static class CrawlPacket {
        private final boolean crawling;
        public CrawlPacket(boolean crawling) { this.crawling = crawling; }
        public static void encode(CrawlPacket msg, FriendlyByteBuf buf) { buf.writeBoolean(msg.crawling); }
        public static CrawlPacket decode(FriendlyByteBuf buf) { return new CrawlPacket(buf.readBoolean()); }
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

    public static class SyncIndicatorPacket {
        private final int mobId;
        private final int mobState;
        private final int hudState;

        public SyncIndicatorPacket(int mobId, int mobState, int hudState) {
            this.mobId = mobId;
            this.mobState = mobState;
            this.hudState = hudState;
        }
        public static void encode(SyncIndicatorPacket msg, FriendlyByteBuf buf) {
            buf.writeInt(msg.mobId);
            buf.writeInt(msg.mobState);
            buf.writeInt(msg.hudState);
        }
        public static SyncIndicatorPacket decode(FriendlyByteBuf buf) {
            return new SyncIndicatorPacket(buf.readInt(), buf.readInt(), buf.readInt());
        }
        public static void handle(SyncIndicatorPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                if (msg.mobId != -1) {
                    if (msg.mobState == 0) CLIENT_MOB_STATE.remove(msg.mobId);
                    else CLIENT_MOB_STATE.put(msg.mobId, msg.mobState);
                }
                CLIENT_HUD_STATE = msg.hudState;
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static class ClientEvents {
        public static final KeyMapping CRAWL_KEY = new KeyMapping("key.farcry_stealth.crawl", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, "key.categories.movement");

        public static void registerKeys(RegisterKeyMappingsEvent event) {
            event.register(CRAWL_KEY);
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
        public static void onRenderNameTag(RenderNameTagEvent event) {
            if (!(event.getEntity() instanceof Mob mob)) return;
            Integer state = CLIENT_MOB_STATE.get(mob.getId());
            if (state == null || state == 0) return;

            PoseStack poseStack = event.getPoseStack();
            poseStack.pushPose();
            poseStack.translate(0.0D, mob.getBbHeight() + 0.65D, 0.0D);
            poseStack.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
            poseStack.scale(-0.04F, -0.04F, 0.04F);

            Component symbol = state == 2
                    ? Component.literal("!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                    : Component.literal("?").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD);

            var font = Minecraft.getInstance().font;
            float x = -font.width(symbol) / 2.0F;
            font.drawInBatch(symbol, x, 0, 0xFFFFFF, false, poseStack.last().pose(), event.getMultiBufferSource(), net.minecraft.client.gui.Font.DisplayMode.NORMAL, 0, event.getPackedLight());
            poseStack.popPose();
        }

        public static void registerOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAbove(VanillaGuiOverlay.CROSSHAIR.id(), "stealth_hud", (gui, guiGraphics, partialTick, screenWidth, screenHeight) -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player == null || mc.options.hideGui) return;

                int x = screenWidth / 2;
                int y = screenHeight / 2 + 16;

                if (CLIENT_HUD_STATE == 2) {
                    guiGraphics.drawCenteredString(mc.font, Component.literal("[ ! ЗАМЕЧЕН ! ]").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), x, y, 0xFF5555);
                } else if (CLIENT_HUD_STATE == 1) {
                    guiGraphics.drawCenteredString(mc.font, Component.literal("[ ? ПОДОЗРЕНИЕ ? ]").withStyle(ChatFormatting.YELLOW), x, y, 0xFFFF55);
                } else if (mc.player.isCrouching() || CLIENT_IS_CRAWLING) {
                    String text = isPlayerInGrass(mc.player) ? "[ СКРЫТ В ТРАВЕ ]" : "[ СКРЫТ ]";
                    guiGraphics.drawCenteredString(mc.font, Component.literal(text).withStyle(ChatFormatting.GREEN), x, y, 0x55FF55);
                }
            });
        }
    }
}
