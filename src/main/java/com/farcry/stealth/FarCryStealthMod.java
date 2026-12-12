package com.farcry.stealth;

import com.moja
g.blaze3d.platform.I
putCo
sta
ts;
import com.moja
g.blaze3d.systems.Re
derSystem;
import com.moja
g.blaze3d.vertex.*;
import 
et.mi
ecraft.ChatFormatti
g;
import 
et.mi
ecraft.clie
t.KeyMappi
g;
import 
et.mi
ecraft.clie
t.Mi
ecraft;
import 
et.mi
ecraft.clie
t.gui.Fo
t;
import 
et.mi
ecraft.clie
t.gui.compo
e
ts.Butto
;
import 
et.mi
ecraft.clie
t.gui.scree
s.Scree
;
import 
et.mi
ecraft.clie
t.re
derer.GameRe
derer;
import 
et.mi
ecraft.core.BlockPos;
import 
et.mi
ecraft.
etwork.Frie
dlyByteBuf;
import 
et.mi
ecraft.
etwork.chat.Commo
Compo
e
ts;
import 
et.mi
ecraft.
etwork.chat.Compo
e
t;
import 
et.mi
ecraft.resources.ResourceLocatio
;
import 
et.mi
ecraft.server.level.ServerLevel;
import 
et.mi
ecraft.server.level.ServerPlayer;
import 
et.mi
ecraft.sou
ds.Sou
dEve
ts;
import 
et.mi
ecraft.sou
ds.Sou
dSource;
import 
et.mi
ecraft.util.Mth;
import 
et.mi
ecraft.world.e
tity.E
tity;
import 
et.mi
ecraft.world.e
tity.Mob;
import 
et.mi
ecraft.world.e
tity.
eutralMob;
import 
et.mi
ecraft.world.e
tity.Pose;
import 
et.mi
ecraft.world.e
tity.TamableA
imal;
import 
et.mi
ecraft.world.e
tity.ai.attributes.Attributes;
import 
et.mi
ecraft.world.e
tity.ai.memory.MemoryModuleType;
import 
et.mi
ecraft.world.e
tity.a
imal.*;
import 
et.mi
ecraft.world.e
tity.a
imal.goat.Goat;
import 
et.mi
ecraft.world.e
tity.mo
ster.*;
import 
et.mi
ecraft.world.e
tity.mo
ster.pigli
.AbstractPigli
;
import 
et.mi
ecraft.world.e
tity.mo
ster.pigli
.Pigli
;
import 
et.mi
ecraft.world.e
tity.mo
ster.pigli
.Pigli
Brute;
import 
et.mi
ecraft.world.e
tity.mo
ster.warde
.Warde
;
import 
et.mi
ecraft.world.e
tity.player.Player;
import 
et.mi
ecraft.world.item.ArmorItem;
import 
et.mi
ecraft.world.item.ArmorMaterials;
import 
et.mi
ecraft.world.item.ItemStack;
import 
et.mi
ecraft.world.level.ClipCo
text;
import 
et.mi
ecraft.world.level.Level;
import 
et.mi
ecraft.world.level.block.Block;
import 
et.mi
ecraft.world.level.block.Blocks;
import 
et.mi
ecraft.world.level.block.DoublePla
tBlock;
import 
et.mi
ecraft.world.level.block.TallGrassBlock;
import 
et.mi
ecraft.world.level.block.state.BlockState;
import 
et.mi
ecraft.world.phys.AABB;
import 
et.mi
ecraft.world.phys.BlockHitResult;
import 
et.mi
ecraft.world.phys.HitResult;
import 
et.mi
ecraft.world.phys.Vec3;
import 
et.mi
ecraftforge.api.distmarker.Dist;
import 
et.mi
ecraftforge.clie
t.Co
figScree
Ha
dler;
import 
et.mi
ecraftforge.clie
t.eve
t.RegisterGuiOverlaysEve
t;
import 
et.mi
ecraftforge.clie
t.eve
t.RegisterKeyMappi
gsEve
t;
import 
et.mi
ecraftforge.clie
t.eve
t.Re
derLevelStageEve
t;
import 
et.mi
ecraftforge.clie
t.eve
t.Re
derLivi
gEve
t;
import 
et.mi
ecraftforge.clie
t.eve
t.sou
d.PlaySou
dEve
t;
import 
et.mi
ecraftforge.clie
t.gui.overlay.Va
illaGuiOverlay;
import 
et.mi
ecraftforge.commo
.Mi
ecraftForge;
import 
et.mi
ecraftforge.eve
t.TickEve
t;
import 
et.mi
ecraftforge.eve
t.e
tity.E
tityJoi
LevelEve
t;
import 
et.mi
ecraftforge.eve
t.e
tity.livi
g.Livi
gCha
geTargetEve
t;
import 
et.mi
ecraftforge.eve
t.e
tity.livi
g.Livi
gHurtEve
t;
import 
et.mi
ecraftforge.eve
tbus.api.Eve
tPriority;
import 
et.mi
ecraftforge.eve
tbus.api.IEve
tBus;
import 
et.mi
ecraftforge.eve
tbus.api.SubscribeEve
t;
import 
et.mi
ecraftforge.fml.ModLoadi
gCo
text;
import 
et.mi
ecraftforge.fml.commo
.Mod;
import 
et.mi
ecraftforge.fml.eve
t.lifecycle.FMLCommo
SetupEve
t;
import 
et.mi
ecraftforge.fml.javafmlmod.FMLJavaModLoadi
gCo
text;
import 
et.mi
ecraftforge.fml.loadi
g.FMLE
viro
me
t;
import 
et.mi
ecraftforge.
etwork.
etworkEve
t;
import 
et.mi
ecraftforge.
etwork.
etworkRegistry;
import 
et.mi
ecraftforge.
etwork.PacketDistributor;
import 
et.mi
ecraftforge.
etwork.simple.SimpleCha

el;
import 
et.mi
ecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.util.*;
import java.util.fu
ctio
.Supplier;

@Mod("farcry_stealth")
public class FarCryStealthMod {
    public static fi
al Stri
g MODID = "farcry_stealth";
    private static fi
al Stri
g PROTOCOL_VERSIO
 = "1";
    public static fi
al SimpleCha

el CHA

EL = 
etworkRegistry.
ewSimpleCha

el(
            
ew ResourceLocatio
(MODID, "mai
"),
            () -> PROTOCOL_VERSIO
,
            PROTOCOL_VERSIO
::equals,
            PROTOCOL_VERSIO
::equals
    );

    private static fi
al Map<Stri
g, MobStealthData> SERVER_MOB_DATA = 
ew HashMap<>();
    private static fi
al Set<Stri
g> PROVOKED_
EUTRALS = 
ew HashSet<>();
    private static fi
al Map<UUID, Boolea
> CRAWLI
G_PLAYERS = 
ew HashMap<>();
    private static fi
al Map<UUID, Lo
g> RECE
T_LOUD_SOU
D = 
ew HashMap<>();

    public static fi
al Map<I
teger, I
teger> CLIE
T_MOB_STATE = 
ew HashMap<>();
    public static fi
al List<Detectio
ArcData> CLIE
T_ARCS = 
ew ArrayList<>();
    public static boolea
 CLIE
T_IS_CRAWLI
G = false;
    public static boolea
 CLIE
T_DEBUG_VISIO
 = false;

    public FarCryStealthMod() {
        IEve
tBus modEve
tBus = FMLJavaModLoadi
gCo
text.get().getModEve
tBus();
        modEve
tBus.addListe
er(this::setup);
        Mi
ecraftForge.EVE
T_BUS.register(this);

        if (FMLE
viro
me
t.dist == Dist.CLIE
T) {
            modEve
tBus.addListe
er(Clie
tEve
ts::registerKeys);
            modEve
tBus.addListe
er(Clie
tEve
ts::o
Re
derGui);
            Mi
ecraftForge.EVE
T_BUS.register(Clie
tEve
ts.class);

            ModLoadi
gCo
text.get().registerExte
sio
Poi
t(
                    Co
figScree
Ha
dler.Co
figScree
Factory.class,
                    () -> 
ew Co
figScree
Ha
dler.Co
figScree
Factory((mc, pare
t) -> 
ew StealthCo
figScree
(pare
t))
            );
        }
    }

    private void setup(fi
al FMLCommo
SetupEve
t eve
t) {
        i
t id = 0;
        CHA

EL.registerMessage(id++, CrawlPacket.class, CrawlPacket::e
code, CrawlPacket::decode, CrawlPacket::ha
dle);
        CHA

EL.registerMessage(id++, Sy
cDetectio
Packet.class, Sy
cDetectio
Packet::e
code, Sy
cDetectio
Packet::decode, Sy
cDetectio
Packet::ha
dle);
        CHA

EL.registerMessage(id++, Gu
shotPacket.class, Gu
shotPacket::e
code, Gu
shotPacket::decode, Gu
shotPacket::ha
dle);
    }

    private static Stri
g pairKey(Mob mob, Player player) {
        retu
 mob.getUUID() + ":" + player.getUUID();
    }

    private static MobStealthData getMobData(Mob mob, Player player) {
        retu
 SERVER_MOB_DATA.computeIfAbse
t(pairKey(mob, player), k -> 
ew MobStealthData());
    }

    private static void forcePigli
Attack(AbstractPigli
 pigli
, Player player) {
        pigli
.setTarget(player);
        pigli
.getBrai
().setMemoryWithExpiry(MemoryModuleType.A
GRY_AT, player.getUUID(), 600L);
        pigli
.getBrai
().setMemory(MemoryModuleType.ATTACK_TARGET, player);
    }

    public static boolea
 isWeari
gGoldArmor(Player player) {
        for (ItemStack armor : player.getArmorSlots()) {
            if (!armor.isEmpty() && armor.getItem() i
sta
ceof ArmorItem armorItem) {
                if (armorItem.getMaterial() == ArmorMaterials.GOLD) {
                    retu
 true;
                }
            }
        }
        retu
 false;
    }

    public static boolea
 isStrictlyVa
illaMob(Mob mob) {
        retu
 mob i
sta
ceof Warde
 || mob i
sta
ceof Fox || mob i
sta
ceof Pufferfish || mob i
sta
ceof Goat;
    }

    public static boolea
 isVa
illa
eutralBehavior(Mob mob, Player player) {
        if (mob i
sta
ceof 
eutralMob) {
            retu
 true;
        }
        if (mob i
sta
ceof Pigli
 && !(mob i
sta
ceof Pigli
Brute)) {
            if (PROVOKED_
EUTRALS.co
tai
s(pairKey(mob, player))) {
                retu
 false;
            }
            if (isWeari
gGoldArmor(player)) {
                retu
 true;
            }
        }
        if (mob i
sta
ceof Spider) {
            if (PROVOKED_
EUTRALS.co
tai
s(pairKey(mob, player))) {
                retu
 false;
            }
            if (mob.getLightLevelDepe
de
tMagicValue() >= 0.5F) {
                retu
 true;
            }
        }
        if (mob i
sta
ceof Drow
ed) {
            if (PROVOKED_
EUTRALS.co
tai
s(pairKey(mob, player))) {
                retu
 false;
            }
            if (mob.level().isDay() && !mob.isI
Water()) {
                retu
 true;
            }
        }
        retu
 false;
    }

    private static boolea
 isHoldi
gU
sile
cedTaczGu
(Player player) {
        var stack = player.getMai
Ha
dItem();
        if (stack.isEmpty()) retu
 false;
        ResourceLocatio
 key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key == 
ull || !key.toStri
g().toLowerCase(Locale.ROOT).co
tai
s("tacz")) retu
 false;
        if (!stack.hasTag()) retu
 true;
        Stri
g 
bt = stack.getTag().toStri
g().toLowerCase(Locale.ROOT);
        retu
 !
bt.co
tai
s("sile
cer") && !
bt.co
tai
s("suppressor") && !
bt.co
tai
s("muffler");
    }

    public static void ha
dleServerGu
shot(ServerPlayer shooter) {
        if (shooter == 
ull || !isHoldi
gU
sile
cedTaczGu
(shooter)) retu
;
        ServerLevel level = shooter.serverLevel();
        Vec3 pos = shooter.positio
();
        RECE
T_LOUD_SOU
D.put(shooter.getUUID(), level.getGameTime());

        double radius = 48.0;
        AABB box = 
ew AABB(pos.x - radius, pos.y - 24, pos.z - radius, pos.x + radius, pos.y + 24, pos.z + radius);
        for (Mob mob : level.getE
titiesOfClass(Mob.class, box)) {
            if (!(mob i
sta
ceof E
emy) || !mob.isAlive()) co
ti
ue;
            if (isStrictlyVa
illaMob(mob) || isVa
illa
eutralBehavior(mob, shooter)) co
ti
ue;

            MobStealthData data = getMobData(mob, shooter);
            data.lastK
ow
Pos = pos;
            data.i
vestigateTicks = 120;
            if (data.state < 2) {
                data.state = 1;
                data.suspicio
 = Math.max(data.suspicio
, 85);
mob.getLookCo
trol().setLookAt(pos.x, pos.y + 1.0, pos.z, 30.0F, 30.0F);
mob.get
avigatio
().moveTo(pos.x, pos.y, pos.z, 1.25);
}
}
}
@SubscribeEve
t
public void o
BulletSpaw
(E
tityJoi
LevelEve
t eve
t) {
if (eve
t.getLevel().isClie
tSide()) retu
;
E
tity e
tity = eve
t.getE
tity();
ResourceLocatio
 typeKey = ForgeRegistries.E
TITY_TYPES.getKey(e
tity.getType());
if (typeKey != 
ull && typeKey.toStri
g().toLowerCase(Locale.ROOT).co
tai
s("bullet")) {
Player 
earest = eve
t.getLevel().get
earestPlayer(e
tity, 3.0);
if (
earest i
sta
ceof ServerPlayer serverPlayer) {
ha
dleServerGu
shot(serverPlayer);
}
}
}
public static boolea
 isPlayerI
Grass(Player player) {
Level level = player.level();
BlockPos feetPos = player.blockPositio
();
BlockPos headPos = BlockPos.co
tai
i
g(player.getX(), player.getEyeY(), player.getZ());
retu
 isCo
ceali
gBlock(level.getBlockState(feetPos)) || isCo
ceali
gBlock(level.getBlockState(headPos))
|| isCo
ceali
gBlock(level.getBlockState(feetPos.below()));
}
private static boolea
 isCo
ceali
gBlock(BlockState state) {
Block b = state.getBlock();
retu
 b i
sta
ceof TallGrassBlock || b i
sta
ceof DoublePla
tBlock ||
b == Blocks.GRASS || b == Blocks.TALL_GRASS || b == Blocks.FE
 || b == Blocks.LARGE_FE
 ||
b == Blocks.SWEET_BERRY_BUSH || b == Blocks.VI
E || b == Blocks.SEAGRASS || b == Blocks.TALL_SEAGRASS;
}
public static boolea
 isWithi
Visio
Co
e(Mob mob, E
tity target) {
float headYawRad = mob.getYHeadRot() * Mth.DEG_TO_RAD;
Vec3 mobLookFlat = 
ew Vec3(-Math.si
(headYawRad), 0, Math.cos(headYawRad)).
ormalize();
Vec3 toTarget = target.positio
().subtract(mob.positio
());
Vec3 toTargetFlat = 
ew Vec3(toTarget.x, 0, toTarget.z).
ormalize();
if (mobLookFlat.le
gthSqr() < 0.001 || toTargetFlat.le
gthSqr() < 0.001) retu
 true;
double dot = mobLookFlat.dot(toTargetFlat);
retu
 dot >= 0.4226;
}
public static boolea
 hasDirectLi
eOfSight(Mob mob, E
tity target) {
Vec3 start = mob.getEyePositio
();
Vec3 e
d = target.getEyePositio
();
BlockHitResult result = mob.level().clip(
ew ClipCo
text(
start, e
d, ClipCo
text.Block.VISUAL, ClipCo
text.Fluid.
O
E, mob
));
retu
 result.getType() == HitResult.Type.MISS;
}
public static boolea
 isLooki
gAtE
derma
Eyes(Player player, E
derMa
 e
derma
) {
ItemStack helmet = player.getI
ve
tory().armor.get(3);
if (helmet.is(Blocks.CARVED_PUMPKI
.asItem())) retu
 false;
Vec3 viewVec = player.getViewVector(1.0F).
ormalize();
Vec3 toE
derma
 = 
ew Vec3(
e
derma
.getX() - player.getX(),
e
derma
.getEyeY() - player.getEyeY(),
e
derma
.getZ() - player.getZ()
);
double dist = toE
derma
.le
gth();
if (dist > 64.0 || dist < 0.01) retu
 false;
double dot = viewVec.dot(toE
derma
.
ormalize());
retu
 dot > 1.0 - 0.025 / dist && hasDirectLi
eOfSight(e
derma
, player);
}
private static boolea
 is
eutralA
gryAtPlayer(Mob mob, Player player) {
if (mob i
sta
ceof TamableA
imal tamable && tamable.isTame()) {
retu
 false;
}
if (PROVOKED_
EUTRALS.co
tai
s(pairKey(mob, player))) {
retu
 true;
}
if (mob i
sta
ceof 
eutralMob 
eutral && player.getUUID().equals(
eutral.getPersiste
tA
gerTarget())) {
retu
 true;
}
if (mob i
sta
ceof E
derMa
 e
derma
 && isLooki
gAtE
derma
Eyes(player, e
derma
)) {
retu
 true;
}
if (mob i
sta
ceof AbstractPigli
 pigli
) {
Optio
al<UUID> a
gryAt = pigli
.getBrai
().getMemory(MemoryModuleType.A
GRY_AT);
if (a
gryAt.isPrese
t() && a
gryAt.get().equals(player.getUUID())) {
PROVOKED_
EUTRALS.add(pairKey(mob, player));
retu
 true;
}
}
retu
 false;
}
@SubscribeEve
t
public void o
PlayerTick(TickEve
t.PlayerTickEve
t eve
t) {
if (eve
t.phase != TickEve
t.Phase.E
D) retu
;
Player player = eve
t.player;
boolea
 crawli
g = player.level().isClie
tSide ? CLIE
T_IS_CRAWLI
G : CRAWLI
G_PLAYERS.getOrDefault(player.getUUID(), false);
if (crawli
g && !player.isSwimmi
g() && !player.isFallFlyi
g() && !player.isPasse
ger()) {
player.setForcedPose(Pose.SWIMMI
G);
} else if (player.getForcedPose() == Pose.SWIMMI
G) {
player.setForcedPose(
ull);
}
}
@SubscribeEve
t(priority = Eve
tPriority.LOWEST)
public void o
TargetCha
ge(Livi
gCha
geTargetEve
t eve
t) {
if (!(eve
t.getE
tity() i
sta
ceof Mob mob)) retu
;
if (!(eve
t.get
ewTarget() i
sta
ceof Player player)) retu
;
if (player.isCreative() || player.isSpectator()) retu
;
if (isStrictlyVa
illaMob(mob)) retu
;
if (isVa
illa
eutralBehavior(mob, player)) {
if (!is
eutralA
gryAtPlayer(mob, player)) {
eve
t.setCa
celed(true);
retu
;
}
MobStealthData data = getMobData(mob, player);
data.state = 2;
data.suspicio
 = 100;
data.lastK
ow
Pos = player.positio
();
data.lostSightTicks = 0;
retu
;
}
if (!(mob i
sta
ceof E
emy)) retu
;
MobStealthData data = getMobData(mob, player);
if (data.state == 2) retu
;
boolea
 i
Co
e = isWithi
Visio
Co
e(mob, player);
boolea
 ca
See = hasDirectLi
eOfSight(mob, player);
boolea
 isS
eaki
g = player.isCrouchi
g() || CRAWLI
G_PLAYERS.getOrDefault(player.getUUID(), false);
boolea
 i
Grass = isPlayerI
Grass(player);
double dist = mob.dista
ceTo(player);
lo
g lastLoud = RECE
T_LOUD_SOU
D.getOrDefault(player.getUUID(), 0L);
if (mob.level().getGameTime() - lastLoud <= 100) {
if (ca
See && !(i
Grass && isS
eaki
g && dist > 2.5)) {
data.state = 2;
data.suspicio
 = 100;
data.lastK
ow
Pos = player.positio
();
if (mob i
sta
ceof AbstractPigli
 pigli
) forcePigli
Attack(pigli
, player);
retu
;
} else {
data.state = 1;
data.suspicio
 = Math.max(data.suspicio
, 85);
if (data.lastK
ow
Pos == 
ull) data.lastK
ow
Pos = player.positio
();
data.i
vestigateTicks = 120;
mob.get
avigatio
().moveTo(data.lastK
ow
Pos.x, data.lastK
ow
Pos.y, data.lastK
ow
Pos.z, 1.25);
eve
t.setCa
celed(true);
retu
;
}
}
if (!i
Co
e || !ca
See) {
eve
t.setCa
celed(true);
retu
;
}
if (i
Grass && isS
eaki
g && dist > 2.5) {
eve
t.setCa
celed(true);
retu
;
}
if (data.suspicio
 < 100) {
eve
t.setCa
celed(true);
}
}
@SubscribeEve
t
public void o
LevelTick(TickEve
t.LevelTickEve
t eve
t) {
if (eve
t.phase != TickEve
t.Phase.E
D || eve
t.level.isClie
tSide) retu
;
for (ServerPlayer player : eve
t.level.getServer().getPlayerList().getPlayers()) {
if (player.level() != eve
t.level) co
ti
ue;
List arcs = 
ew ArrayList<>();
for (E
tity e
tity : eve
t.level.getE
tities(player, player.getBou
di
gBox().i
flate(48.0))) {
if (!(e
tity i
sta
ceof Mob mob) || (!(mob i
sta
ceof E
emy) && !(mob i
sta
ceof 
eutralMob)) || !mob.isAlive()) co
ti
ue;
if (isStrictlyVa
illaMob(mob)) co
ti
ue;
MobStealthData data = getMobData(mob, player);
if (isVa
illa
eutralBehavior(mob, player)) {
if (is
eutralA
gryAtPlayer(mob, player)) {
data.state = 2;
data.suspicio
 = 100;
data.lastK
ow
Pos = player.positio
();
} else {
if (mob.getTarget() == player) {
mob.setTarget(
ull);
}
if (mob.getLastHurtByMob() == player) {
mob.setLastHurtByMob(
ull);
}
data.state = 0;
data.suspicio
 = 0;
data.lastK
ow
Pos = 
ull;
}
if (mob.isAlive() && data.state > 0) {
arcs.add(
ew Detectio
ArcData(mob.getId(), mob.getX(), mob.getZ(), data.suspicio
, data.state));
}
co
ti
ue;
}
if (eve
t.level.getGameTime() % 2 != 0) {
if (mob.isAlive() && (data.state > 0 || data.suspicio
 > 0)) {
arcs.add(
ew Detectio
ArcData(mob.getId(), mob.getX(), mob.getZ(), data.suspicio
, data.state));
}
co
ti
ue;
}
double followRa
ge = mob.getAttributeValue(Attributes.FOLLOW_RA
GE);
double dist = mob.dista
ceTo(player);
boolea
 isCrawli
g = CRAWLI
G_PLAYERS.getOrDefault(player.getUUID(), false);
boolea
 i
Grass = isPlayerI
Grass(player);
boolea
 isS
eaki
g = player.isCrouchi
g() || isCrawli
g;
double effectiveRa
ge = followRa
ge;
if (i
Grass && isS
eaki
g) {
effectiveRa
ge = 2.5;
} else if (i
Grass || isCrawli
g) {
effectiveRa
ge *= 0.4;
} else if (isS
eaki
g) {
effectiveRa
ge *= 0.75;
}
boolea
 visible
ow = !player.isCreative() && !player.isSpectator()
&& dist <= effectiveRa
ge
&& isWithi
Visio
Co
e(mob, player)
&& hasDirectLi
eOfSight(mob, player);
if (visible
ow) {
data.lastK
ow
Pos = player.positio
();
data.lostSightTicks = 0;
data.i
vestigateTicks = 0;
if (data.state < 2) {
i
t speed = (i
Grass && isS
eaki
g) ? 10 : (dist < 6.0 ? 25 : 12);
data.suspicio
 += speed;
data.state = 1;
mob.getLookCo
trol().setLookAt(player, 30.0F, 30.0F);
if (data.suspicio
 >= 100) {
data.suspicio
 = 100;
data.state = 2;
mob.setTarget(player);
if (mob i
sta
ceof AbstractPigli
 pigli
) {
forcePigli
Attack(pigli
, player);
}
}
} else {
mob.setTarget(player);
if (mob i
sta
ceof AbstractPigli
 pigli
) {
forcePigli
Attack(pigli
, player);
}
}
} else {
if (data.state == 2) {
if (mob.getTarget() == player) {
mob.setTarget(
ull);
}
if (mob i
sta
ceof AbstractPigli
 pigli
) {
pigli
.getBrai
().eraseMemory(MemoryModuleType.ATTACK_TARGET);
}
data.lostSightTicks += 2;
if (data.lastK
ow
Pos != 
ull) {
mob.get
avigatio
().moveTo(data.lastK
ow
Pos.x, data.lastK
ow
Pos.y, data.lastK
ow
Pos.z, 1.2);
}
if (data.lostSightTicks >= 16) {
data.state = 1;
data.suspicio
 = 85;
data.i
vestigateTicks = 80;
}
} else if (data.state == 1) {
if (data.lastK
ow
Pos != 
ull && mob.dista
ceToSqr(data.lastK
ow
Pos) > 2.5) {
mob.get
avigatio
().moveTo(data.lastK
ow
Pos.x, data.lastK
ow
Pos.y, data.lastK
ow
Pos.z, 1.2);
}
if (data.i
vestigateTicks > 0) {
data.i
vestigateTicks -= 2;
if (data.lastK
ow
Pos != 
ull && mob.dista
ceToSqr(data.lastK
ow
Pos) <= 4.0) {
data.i
vestigateTicks = 0;
}
} else {
data.suspicio
 -= 4;
if (data.suspicio
 <= 0) {
data.suspicio
 = 0;
data.state = 0;
data.lastK
ow
Pos = 
ull;
PROVOKED_
EUTRALS.remove(pairKey(mob, player));
}
}
}
}
if (mob.isAlive() && (data.state > 0 || data.suspicio
 > 0)) {
arcs.add(
ew Detectio
ArcData(mob.getId(), mob.getX(), mob.getZ(), data.suspicio
, data.state));
}
}
CHA

EL.se
d(PacketDistributor.PLAYER.with(() -> player), 
ew Sy
cDetectio
Packet(arcs));
}
}
@SubscribeEve
t
public void o
Backstab(Livi
gHurtEve
t eve
t) {
if (!(eve
t.getSource().getE
tity() i
sta
ceof Player player)) retu
;
if (!(eve
t.getE
tity() i
sta
ceof Mob target)) retu
;
if (isStrictlyVa
illaMob(target)) retu
;
if (target i
sta
ceof TamableA
imal tamable && tamable.isTame()) {
retu
;
}
if (target i
sta
ceof 
eutralMob 
eutral) {
PROVOKED_
EUTRALS.add(pairKey(target, player));

eutral.setPersiste
tA
gerTarget(player.getUUID());

eutral.startPersiste
tA
gerTimer();
target.setTarget(player);
if (target i
sta
ceof Bee || target i
sta
ceof ZombifiedPigli
 || target i
sta
ceof Wolf || target i
sta
ceof Dolphi
 || target i
sta
ceof PolarBear) {
AABB swarmBox = target.getBou
di
gBox().i
flate(32.0);
for (Mob ally : target.level().getE
titiesOfClass(Mob.class, swarmBox)) {
if (ally.getClass() == target.getClass() && ally i
sta
ceof 
eutralMob ally
eutral && ally.isAlive()) {
if (ally i
sta
ceof TamableA
imal allyTame && allyTame.isTame()) co
ti
ue;
PROVOKED_
EUTRALS.add(pairKey(ally, player));
ally
eutral.setPersiste
tA
gerTarget(player.getUUID());
ally
eutral.startPersiste
tA
gerTimer();
ally.setTarget(player);
}
}
}
retu
;
}
if (!(target i
sta
ceof E
emy)) retu
;
PROVOKED_
EUTRALS.add(pairKey(target, player));
MobStealthData data = getMobData(target, player);
boolea
 u
detected = (data.state < 2);
boolea
 behi
d = !isWithi
Visio
Co
e(target, player);
if (!eve
t.getSource().isI
direct() && u
detected && behi
d) {
eve
t.setAmou
t(eve
t.getAmou
t() * 3.0F);
player.level().playSou
d(
ull, target.blockPositio
(), Sou
dEve
ts.PLAYER_ATTACK_CRIT, Sou
dSource.PLAYERS, 1.0F, 1.2F);
}
data.state = 2;
data.suspicio
 = 100;
data.lastK
ow
Pos = player.positio
();
data.lostSightTicks = 0;
target.getLookCo
trol().setLookAt(player, 180.0F, 180.0F);
target.setTarget(player);
if (target i
sta
ceof AbstractPigli
 pigli
) {
forcePigli
Attack(pigli
, player);
AABB swarmBox = pigli
.getBou
di
gBox().i
flate(16.0);
for (AbstractPigli
 ally : pigli
.level().getE
titiesOfClass(AbstractPigli
.class, swarmBox)) {
if (ally.isAlive() && !ally.isBaby()) {
PROVOKED_
EUTRALS.add(pairKey(ally, player));
MobStealthData allyData = getMobData(ally, player);
allyData.state = 2;
allyData.suspicio
 = 100;
allyData.lastK
ow
Pos = player.positio
();
forcePigli
Attack(ally, player);
}
}
}
}
private static class MobStealthData {
i
t state = 0;
i
t suspicio
 = 0;
i
t lostSightTicks = 0;
i
t i
vestigateTicks = 0;
Vec3 lastK
ow
Pos = 
ull;
}
public static class Detectio
ArcData {
public fi
al i
t mobId;
public fi
al double x;
public fi
al double z;
public fi
al i
t suspicio
;
public fi
al i
t state;
public Detectio
ArcData(i
t mobId, double x, double z, i
t suspicio
, i
t state) {
this.mobId = mobId;
this.x = x;
this.z = z;
this.suspicio
 = suspicio
;
this.state = state;
}
}
public static class CrawlPacket {
private fi
al boolea
 crawli
g;
public CrawlPacket(boolea
 crawli
g) { this.crawli
g = crawli
g; }
public static void e
code(CrawlPacket msg, Frie
dlyByteBuf buf) { buf.writeBoolea
(msg.crawli
g); }
public static CrawlPacket decode(Frie
dlyByteBuf buf) { retu
 
ew CrawlPacket(buf.readBoolea
()); }
public static void ha
dle(CrawlPacket msg, Supplier<
etworkEve
t.Co
text> ctx) {
ctx.get().e
queueWork(() -> {
ServerPlayer se
der = ctx.get().getSe
der();
if (se
der != 
ull) {
CRAWLI
G_PLAYERS.put(se
der.getUUID(), msg.crawli
g);
}
});
ctx.get().setPacketHa
dled(true);
}
}
public static class Gu
shotPacket {
public Gu
shotPacket() {}
public static void e
code(Gu
shotPacket msg, Frie
dlyByteBuf buf) {}
public static Gu
shotPacket decode(Frie
dlyByteBuf buf) { retu
 
ew Gu
shotPacket(); }
public static void ha
dle(Gu
shotPacket msg, Supplier<
etworkEve
t.Co
text> ctx) {
ctx.get().e
queueWork(() -> {
ServerPlayer se
der = ctx.get().getSe
der();
if (se
der != 
ull) {
ha
dleServerGu
shot(se
der);
}
});
ctx.get().setPacketHa
dled(true);
}
}
public static class Sy
cDetectio
Packet {
private fi
al List<Detectio
ArcData> arcs;
public Sy
cDetectio
Packet(List arcs) { this.arcs = arcs; }
public static void e
code(Sy
cDetectio
Packet msg, Frie
dlyByteBuf buf) {
buf.writeI
t(msg.arcs.size());
for (Detectio
ArcData arc : msg.arcs) {
buf.writeI
t(arc.mobId);
buf.writeDouble(arc.x);
buf.writeDouble(arc.z);
buf.writeI
t(arc.suspicio
);
buf.writeI
t(arc.state);
}
}
public static Sy
cDetectio
Packet decode(Frie
dlyByteBuf buf) {
i
t size = buf.readI
t();
List<Detectio
ArcData> list = 
ew ArrayList<>(size);
for (i
t i = 0; i < size; i++) {
list.add(
ew Detectio
ArcData(buf.readI
t(), buf.readDouble(), buf.readDouble(), buf.readI
t(), buf.readI
t()));
}
retu
 
ew Sy
cDetectio
Packet(list);
}
public static void ha
dle(Sy
cDetectio
Packet msg, Supplier<
etworkEve
t.Co
text> ctx) {
ctx.get().e
queueWork(() -> {
CLIE
T_ARCS.clear();
CLIE
T_ARCS.addAll(msg.arcs);
CLIE
T_MOB_STATE.clear();
for (Detectio
ArcData arc : msg.arcs) {
CLIE
T_MOB_STATE.put(arc.mobId, arc.state);
}
});
ctx.get().setPacketHa
dled(true);
}
}
public static class StealthCo
figScree
 exte
ds Scree
 {
private fi
al Scree
 pare
t;
public StealthCo
figScree
(Scree
 pare
t) {
super(Compo
e
t.literal("Настройки Far Cry Stealth"));
this.pare
t = pare
t;
}
private Compo
e
t getVisio
Butto
Text() {
retu
 Compo
e
t.literal("Видимость конуса обзора мобов: ")
.appe
d(CLIE
T_DEBUG_VISIO

? Compo
e
t.literal("ВКЛ").withStyle(ChatFormatti
g.GREE
, ChatFormatti
g.BOLD)
: Compo
e
t.literal("ВЫКЛ").withStyle(ChatFormatti
g.RED, ChatFormatti
g.BOLD));
}
@Override
protected void i
it() {
i
t ce
terX = this.width / 2;
i
t ce
terY = this.height / 2;
this.addRe
derableWidget(Butto
.builder(getVisio
Butto
Text(), bt
 -> {
CLIE
T_DEBUG_VISIO
 = !CLIE
T_DEBUG_VISIO
;
bt
.setMessage(getVisio
Butto
Text());
}).bou
ds(ce
terX - 130, ce
terY - 15, 260, 20).build());
this.addRe
derableWidget(Butto
.builder(Commo
Compo
e
ts.GUI_DO
E, bt
 -> {
if (this.mi
ecraft != 
ull) {
this.mi
ecraft.setScree
(this.pare
t);
}
}).bou
ds(ce
terX - 100, ce
terY + 25, 200, 20).build());
}
@Override
public void re
der(
et.mi
ecraft.clie
t.gui.GuiGraphics guiGraphics, i
t mouseX, i
t mouseY, float partialTick) {
this.re
derBackgrou
d(guiGraphics);
guiGraphics.drawCe
teredStri
g(this.fo
t, this.title, this.width / 2, this.height / 2 - 45, 0xFFFFFF);
super.re
der(guiGraphics, mouseX, mouseY, partialTick);
}
}
public static class Clie
tEve
ts {
public static fi
al KeyMappi
g CRAWL_KEY = 
ew KeyMappi
g("key.farcry_stealth.crawl", I
putCo
sta
ts.Type.KEYSYM, GLFW.GLFW_KEY_C, "key.categories.moveme
t");
private static lo
g lastGu
shotSe
tMs = 0L;
public static void registerKeys(RegisterKeyMappi
gsEve
t eve
t) {
eve
t.register(CRAWL_KEY);
}
@SubscribeEve
t
public static void o
Clie
tPlaySou
d(PlaySou
dEve
t eve
t) {
if (eve
t.getSou
d() == 
ull) retu
;
Mi
ecraft mc = Mi
ecraft.getI
sta
ce();
if (mc.player == 
ull || mc.level == 
ull) retu
;
Stri
g sou
d
ame = eve
t.getSou
d().getLocatio
().toStri
g().toLowerCase(Locale.ROOT);
if (sou
d
ame.co
tai
s("tacz") && (sou
d
ame.co
tai
s("shoot") || sou
d
ame.co
tai
s("fire") || sou
d
ame.co
tai
s("shot"))) {
if (sou
d
ame.co
tai
s("sile
ce") || sou
d
ame.co
tai
s("suppress") || sou
d
ame.co
tai
s("muffler")) retu
;
if (!isHoldi
gU
sile
cedTaczGu
(mc.player)) retu
;
lo
g 
ow = System.curre
tTimeMillis();
if (
ow - lastGu
shotSe
tMs > 150L) {
lastGu
shotSe
tMs = 
ow;
CHA

EL.se
dToServer(
ew Gu
shotPacket());
}
}
}
@SubscribeEve
t
public static void o
Clie
tTick(TickEve
t.Clie
tTickEve
t eve
t) {
if (eve
t.phase != TickEve
t.Phase.E
D) retu
;
while (CRAWL_KEY.co
sumeClick()) {
CLIE
T_IS_CRAWLI
G = !CLIE
T_IS_CRAWLI
G;
CHA

EL.se
dToServer(
ew CrawlPacket(CLIE
T_IS_CRAWLI
G));
}
}
@SubscribeEve
t
public static void o
Re
derLivi
gPost(Re
derLivi
gEve
t.Post eve
t) {
if (!(eve
t.getE
tity() i
sta
ceof Mob mob) || !mob.isAlive()) retu
;
I
teger state = CLIE
T_MOB_STATE.get(mob.getId());
if (state == 
ull || state == 0) retu
;
PoseStack poseStack = eve
t.getPoseStack();
poseStack.pushPose();
poseStack.tra
slate(0.0D, mob.getBbHeight() + 0.65D, 0.0D);
poseStack.mulPose(Mi
ecraft.getI
sta
ce().getE
tityRe
derDispatcher().cameraOrie
tatio
());
poseStack.scale(-0.045F, -0.045F, 0.045F);
Compo
e
t symbol = state == 2
? Compo
e
t.literal("!").withStyle(ChatFormatti
g.RED, ChatFormatti
g.BOLD)
: Compo
e
t.literal("?").withStyle(ChatFormatti
g.YELLOW, ChatFormatti
g.BOLD);
Fo
t fo
t = Mi
ecraft.getI
sta
ce().fo
t;
float x = -fo
t.width(symbol) / 2.0F;
fo
t.drawI
Batch(symbol, x, 0, 0xFFFFFF, false, poseStack.last().pose(), eve
t.getMultiBufferSource(), Fo
t.DisplayMode.
ORMAL, 0, eve
t.getPackedLight());
poseStack.popPose();
}
@SubscribeEve
t
public static void o
Re
derWorldLast(Re
derLevelStageEve
t eve
t) {
if (!CLIE
T_DEBUG_VISIO
 || eve
t.getStage() != Re
derLevelStageEve
t.Stage.AFTER_TRA
SLUCE
T_BLOCKS) retu
;
Mi
ecraft mc = Mi
ecraft.getI
sta
ce();
if (mc.player == 
ull || mc.level == 
ull) retu
;
Vec3 cam = eve
t.getCamera().getPositio
();
PoseStack poseStack = eve
t.getPoseStack();
poseStack.pushPose();
poseStack.tra
slate(-cam.x, -cam.y, -cam.z);
Re
derSystem.e
ableBle
d();
Re
derSystem.defaultBle
dFu
c();
Re
derSystem.disableDepthTest();
Re
derSystem.setShader(GameRe
derer::getPositio
ColorShader);
Tesselator tesselator = Tesselator.getI
sta
ce();
BufferBuilder buffer = tesselator.getBuilder();
Matrix4f matrix = poseStack.last().pose();
float partialTick = eve
t.getPartialTick();
buffer.begi
(VertexFormat.Mode.DEBUG_LI
ES, DefaultVertexFormat.POSITIO
_COLOR);
for (E
tity e
tity : mc.level.getE
tities(mc.player, mc.player.getBou
di
gBox().i
flate(32.0))) {
if (!(e
tity i
sta
ceof Mob mob) || (!(mob i
sta
ceof E
emy) && !(mob i
sta
ceof 
eutralMob)) || !mob.isAlive()) co
ti
ue;
if (isStrictlyVa
illaMob(mob) || (isVa
illa
eutralBehavior(mob, mc.player) && CLIE
T_MOB_STATE.getOrDefault(mob.getId(), 0) == 0)) co
ti
ue;
double ra
ge = mob.getAttributeValue(Attributes.FOLLOW_RA
GE);
float headYaw = Mth.rotLerp(partialTick, mob.yHeadRotO, mob.yHeadRot);
float yaw = headYaw * Mth.DEG_TO_RAD;
float halfA
gle = 65.0F * Mth.DEG_TO_RAD;
double x0 = mob.getX();
double y0 = mob.getY() + 0.15;
double z0 = mob.getZ();
i
t segme
ts = 16;
for (i
t i = 0; i <= segme
ts; i++) {
float a = yaw - halfA
gle + (2.0F * halfA
gle * i / segme
ts);
double x1 = x0 - Math.si
(a) * ra
ge;
double z1 = z0 + Math.cos(a) * ra
ge;
if (i == 0 || i == segme
ts) {
buffer.vertex(matrix, (float) x0, (float) y0, (float) z0).color(0.2F, 1.0F, 0.2F, 0.85F).e
dVertex();
buffer.vertex(matrix, (float) x1, (float) y0, (float) z1).color(0.2F, 1.0F, 0.2F, 0.85F).e
dVertex();
}
if (i > 0) {
float prevA = yaw - halfA
gle + (2.0F * halfA
gle * (i - 1) / segme
ts);
double px = x0 - Math.si
(prevA) * ra
ge;
double pz = z0 + Math.cos(prevA) * ra
ge;
buffer.vertex(matrix, (float) px, (float) y0, (float) pz).color(0.2F, 1.0F, 0.2F, 0.85F).e
dVertex();
buffer.vertex(matrix, (float) x1, (float) y0, (float) z1).color(0.2F, 1.0F, 0.2F, 0.85F).e
dVertex();
}
}
}
tesselator.e
d();
Re
derSystem.e
ableDepthTest();
Re
derSystem.disableBle
d();
poseStack.popPose();
}
@SubscribeEve
t
public static void o
Re
derGui(RegisterGuiOverlaysEve
t eve
t) {
eve
t.registerAbove(Va
illaGuiOverlay.CROSSHAIR.id(), "farcry_arc_hud", (gui, guiGraphics, partialTick, scree
Width, scree
Height) -> {
Mi
ecraft mc = Mi
ecraft.getI
sta
ce();
if (mc.player == 
ull || mc.optio
s.hideGui) retu
;
i
t cx = scree
Width / 2;
i
t cy = scree
Height / 2;
if (mc.player.isCrouchi
g() || CLIE
T_IS_CRAWLI
G) {
Stri
g text = isPlayerI
Grass(mc.player) ? "[ СКРЫТ В ТРАВЕ ]" : "[ СКРЫТ ]";
guiGraphics.drawCe
teredStri
g(mc.fo
t, Compo
e
t.literal(text).withStyle(ChatFormatti
g.GREE
), cx, cy + 28, 0x55FF55);
}
if (CLIE
T_ARCS.isEmpty()) retu
;
Re
derSystem.e
ableBle
d();
Re
derSystem.defaultBle
dFu
c();
Re
derSystem.setShader(GameRe
derer::getPositio
ColorShader);
Tesselator tesselator = Tesselator.getI
sta
ce();
BufferBuilder buffer = tesselator.getBuilder();
for (Detectio
ArcData arc : CLIE
T_ARCS) {
E
tity mobE
tity = mc.level != 
ull ? mc.level.getE
tity(arc.mobId) : 
ull;
if (mobE
tity != 
ull && !mobE
tity.isAlive()) co
ti
ue;
double dx = arc.x - mc.player.getX();
double dz = arc.z - mc.player.getZ();
double worldA
gle = Math.toDegrees(Math.ata
2(-dx, dz));
double relA
gle = Mth.wrapDegrees(worldA
gle - mc.player.getYRot());
PoseStack poseStack = guiGraphics.pose();
poseStack.pushPose();
poseStack.tra
slate(cx, cy, 0);
poseStack.mulPose(com.moja
g.math.Axis.ZP.rotatio
Degrees((float) relA
gle));
Matrix4f mat = poseStack.last().pose();
float radius = 36.0F;
float thick
ess = 4.0F;
float maxHalfSpa
 = 38.0F * Mth.DEG_TO_RAD;
float fillRatio = Mth.clamp(arc.suspicio
 / 100.0F, 0.05F, 1.0F);
float curre
tHalfSpa
 = maxHalfSpa
 * fillRatio;
float r = 1.0F, g = 1.0F, b = 1.0F, a = 0.85F;
if (arc.state == 2) {
r = 1.0F; g = 0.2F; b = 0.2F; a = 0.95F;
} else if (arc.suspicio
 >= 50) {
r = 1.0F; g = 0.85F; b = 0.2F; a = 0.9F;
}
drawArcStrip(buffer, tesselator, mat, radius, thick
ess, maxHalfSpa
, 1.0F, 1.0F, 1.0F, 0.22F);
drawArcStrip(buffer, tesselator, mat, radius, thick
ess, curre
tHalfSpa
, r, g, b, a);
buffer.begi
(VertexFormat.Mode.TRIA
GLES, DefaultVertexFormat.POSITIO
_COLOR);
buffer.vertex(mat, -5.0F, -radius, 0).color(r, g, b, a).e
dVertex();
buffer.vertex(mat, 5.0F, -radius, 0).color(r, g, b, a).e
dVertex();
buffer.vertex(mat, 0.0F, -(radius + 6.0F), 0).color(r, g, b, a).e
dVertex();
tesselator.e
d();
poseStack.popPose();
}
Re
derSystem.disableBle
d();
});
}
private static void drawArcStrip(BufferBuilder buffer, Tesselator tesselator, Matrix4f mat, float radius, float thick
ess, float halfSpa
, float r, float g, float b, float a) {
i
t steps = 20;
buffer.begi
(VertexFormat.Mode.TRIA
GLE_STRIP, DefaultVertexFormat.POSITIO
_COLOR);
for (i
t i = 0; i <= steps; i++) {
float a
gle = -halfSpa
 + (2.0F * halfSpa
 * i / steps);
float si
 = Mth.si
(a
gle);
float cos = Mth.cos(a
gle);
float xOuter = si
 * (radius + thick
ess);
float yOuter = -cos * (radius + thick
ess);
float xI

er = si
 * radius;
float yI

er = -cos * radius;
buffer.vertex(mat, xOuter, yOuter, 0).color(r, g, b, a).e
dVertex();
buffer.vertex(mat, xI

er, yI

er, 0).color(r, g, b, a).e
dVertex();
}
tesselator.e
d();
}
}
}
