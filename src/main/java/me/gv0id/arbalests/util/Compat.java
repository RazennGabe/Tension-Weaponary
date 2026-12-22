package me.gv0id.arbalests.util;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import java.util.List;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
//? if >=1.21.9 {
/*import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.EntityReference;
*///?}
//? if >=1.21.11 {
/*import net.minecraft.world.item.component.TooltipDisplay;
*///?} else {
import net.minecraft.world.item.JukeboxPlayable;
//?}
import net.minecraft.world.level.GameRules;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.component.DataComponents;

/// Small wrappers around vanilla methods whose signatures differ between the supported Minecraft versions.
public final class Compat {
    private Compat() {
    }

    //? if >=1.21.9 {
    /*private static final WeightedList<ExplosionParticleInfo> BLOCK_PARTICLES = WeightedList.<ExplosionParticleInfo>builder()
            .add(new ExplosionParticleInfo(ParticleTypes.POOF, 0.5F, 1.0F))
            .add(new ExplosionParticleInfo(ParticleTypes.SMOKE, 1.0F, 1.0F))
            .build();
    *///?}

    /// Keeps the chunks round an entity loaded (and ticking) for a moment, the way a thrown ender pearl does.
    /// Keeps the chunks round the entity loaded, its own and the ones next to it ticking entities (so it keeps flying
    /// into them out of everyone's view).
    public static void loadChunksAround(ServerLevel level, Entity entity) {
        net.minecraft.world.level.ChunkPos chunk = entity.chunkPosition();
        //? if >=1.21.5 {
        /*level.getChunkSource().addTicketWithRadius(net.minecraft.server.level.TicketType.ENDER_PEARL, chunk, 3);
        *///?} else if >=1.21.2 {
        level.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.ENDER_PEARL, chunk, 3, chunk);
        //?} else {
        /*level.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.PORTAL, chunk, 3, entity.blockPosition());
        *///?}
    }

    /// Level#explode with custom particles and sound. Wind-like (TRIGGER) explosions spawn no block debris particles.
    /// Sends particles to every player in the level however far, and whatever their particle setting (so cosmic
    /// effects show as far as the disc does).
    public static <T extends ParticleOptions> void sendFar(ServerLevel level, T particle, double x, double y, double z,
                                                         int count, double dx, double dy, double dz, double speed) {
        //? if >=1.21.4 {
        level.sendParticles(particle, true, true, x, y, z, count, dx, dy, dz, speed);
        //?} else {
        /*for (ServerPlayer player : level.players()) level.sendParticles(player, particle, true, x, y, z, count, dx, dy, dz, speed);
        *///?}
    }

    public static void explode(Level level, @Nullable Entity source, @Nullable DamageSource damageSource,
                               @Nullable ExplosionDamageCalculator calculator, double x, double y, double z, float power,
                               boolean fire, Level.ExplosionInteraction interaction, ParticleOptions small,
                               ParticleOptions large, Holder<SoundEvent> sound) {
        //? if >=1.21.9 {
        /*level.explode(source, damageSource, calculator, x, y, z, power, fire, interaction, small, large,
                interaction == Level.ExplosionInteraction.TRIGGER ? WeightedList.of() : BLOCK_PARTICLES, sound);
        *///?} else {
        level.explode(source, damageSource, calculator, x, y, z, power, fire, interaction, small, large, sound);
        //?}
    }

    /// The projectiles a crossbow holds, as a list of copies.
    public static List<ItemStack> items(net.minecraft.world.item.component.ChargedProjectiles projectiles) {
        //? if >=26.3 {
        /*return projectiles.itemCopies().toList();
        *///?} else if >=26.1 {
        /*return projectiles.itemCopies();
        *///?} else {
        return projectiles.getItems();
        //?}
    }

    public static boolean deflect(Projectile projectile, ProjectileDeflection deflection, @Nullable Entity deflector,
                                  @Nullable Entity owner, boolean fromAttack) {
        //? if >=1.21.9 {
        /*return projectile.deflect(deflection, deflector, EntityReference.of(owner), fromAttack);
        *///?} else {
        return projectile.deflect(deflection, deflector, owner, fromAttack);
        //?}
    }

    public static void snapTo(Entity entity, double x, double y, double z, float yRot, float xRot) {
        //? if >=1.21.5 {
        /*entity.snapTo(x, y, z, yRot, xRot);
        *///?} else {
        entity.moveTo(x, y, z, yRot, xRot);
        //?}
    }

    public static ServerLevel level(ServerPlayer player) {
        //? if >=1.21.6 {
        /*return player.level();
        *///?} else {
        return player.serverLevel();
        //?}
    }

    public static EquipmentSlot slot(InteractionHand hand) {
        //? if >=1.21.9 {
        /*return hand.asEquipmentSlot();
        *///?} else {
        return LivingEntity.getSlotForHand(hand);
        //?}
    }

    public static boolean doMobSpawning(ServerLevel level) {
        //? if >=1.21.11 {
        /*return level.getGameRules().get(GameRules.SPAWN_MOBS);
        *///?} else {
        return level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
        //?}
    }

    /// Tooltip lines an item stack would show on its own (item text plus component details such as discs and fireworks).
    public static void addStackDetails(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        //? if >=1.21.5 {
        /*stack.addDetailsToTooltip(context, net.minecraft.world.item.component.TooltipDisplay.DEFAULT, null, flag, lines::add);
        *///?} else {
        JukeboxPlayable jukebox = stack.get(DataComponents.JUKEBOX_PLAYABLE);
        if (jukebox != null) jukebox.addToTooltip(context, lines::add, flag);
        stack.getItem().appendHoverText(stack, context, lines, flag);
        //?}
    }

    /// The song a music disc plays, as its jukebox shows it (such as "C418 - cat"), if it has one.
    public static java.util.Optional<Component> songName(ItemStack stack, Item.TooltipContext context) {
        //? if >=26.1 {
        /*return net.minecraft.world.item.JukeboxSong.fromStack(stack).map(song -> song.value().description());
        *///?} else {
        net.minecraft.core.HolderLookup.Provider registries = context.registries();
        if (registries == null) return java.util.Optional.empty();
        return net.minecraft.world.item.JukeboxSong.fromStack(registries, stack).map(song -> song.value().description());
        //?}
    }

    /// Vec3 network codec (vanilla only has one from 1.21.2 on).
    public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, net.minecraft.world.phys.Vec3> VEC3_STREAM_CODEC =
            new net.minecraft.network.codec.StreamCodec<>() {
                public net.minecraft.world.phys.Vec3 decode(io.netty.buffer.ByteBuf buf) {
                    return new net.minecraft.world.phys.Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
                }

                public void encode(io.netty.buffer.ByteBuf buf, net.minecraft.world.phys.Vec3 vec) {
                    buf.writeDouble(vec.x);
                    buf.writeDouble(vec.y);
                    buf.writeDouble(vec.z);
                }
            };

    /// EntityType#create for an entity spawned by game logic (not natural spawning).
    public static <T extends Entity> @Nullable T create(net.minecraft.world.entity.EntityType<T> type, Level level) {
        //? if >=1.21.2 {
        return type.create(level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        //?} else {
        /*return type.create(level);
        *///?}
    }

    public static boolean isOnCooldown(net.minecraft.world.entity.player.Player player, ItemStack stack) {
        //? if >=1.21.2 {
        return player.getCooldowns().isOnCooldown(stack);
        //?} else {
        /*return player.getCooldowns().isOnCooldown(stack.getItem());
        *///?}
    }

    /// Starts an item cooldown for the user. From 1.21.2 on it is stored on the stack as its use-cooldown component.
    public static void addCooldown(Entity user, ItemStack stack, float seconds) {
        //? if >=1.21.2 {
        net.minecraft.world.item.component.UseCooldown cooldown = new net.minecraft.world.item.component.UseCooldown(Math.max(seconds, 0.05F));
        stack.set(DataComponents.USE_COOLDOWN, cooldown);
        if (user instanceof LivingEntity living) cooldown.apply(stack, living);
        //?} else {
        /*if (user instanceof net.minecraft.world.entity.player.Player player)
            player.getCooldowns().addCooldown(stack.getItem(), Math.max(1, (int) (seconds * 20.0F)));
        *///?}
    }

    /// Drops the stack's own cooldown so the item falls back to its default (no-op before 1.21.2).
    public static void clearCooldown(ItemStack stack) {
        //? if >=1.21.2 {
        stack.remove(DataComponents.USE_COOLDOWN);
        //?}
    }

    /// Projectile#spawnProjectile (1.21.2+): initialise, add to the level and run on-spawn enchantment effects.
    public static <T extends Projectile> T spawnProjectile(T projectile, ServerLevel level, ItemStack stack, java.util.function.Consumer<T> init) {
        //? if >=1.21.2 {
        return Projectile.spawnProjectile(projectile, level, stack, init);
        //?} else {
        /*init.accept(projectile);
        level.addFreshEntity(projectile);
        return projectile;
        *///?}
    }

    /// Unit vector of a direction as a Vec3.
    public static net.minecraft.world.phys.Vec3 unitVec(net.minecraft.core.Direction direction) {
        //? if >=1.21.2 {
        return net.minecraft.world.phys.Vec3.atLowerCornerOf(direction.getUnitVec3i());
        //?} else {
        /*return net.minecraft.world.phys.Vec3.atLowerCornerOf(direction.getNormal());
        *///?}
    }

    /// Server-side damage (Entity#hurtServer from 1.21.2 on, Entity#hurt before).
    public static boolean hurt(Entity entity, ServerLevel level, DamageSource source, float amount) {
        //? if >=1.21.2 {
        return entity.hurtServer(level, source, amount);
        //?} else {
        /*return entity.hurt(source, amount);
        *///?}
    }

    //? if >=1.21.2 {
    public static final com.mojang.serialization.Codec<Integer> RGB_COLOR_CODEC = net.minecraft.util.ExtraCodecs.RGB_COLOR_CODEC;
    public static final com.mojang.serialization.Codec<Float> NON_NEGATIVE_FLOAT = net.minecraft.util.ExtraCodecs.NON_NEGATIVE_FLOAT;
    //?} else {
    /*public static final com.mojang.serialization.Codec<Integer> RGB_COLOR_CODEC = com.mojang.serialization.Codec.INT;
    public static final com.mojang.serialization.Codec<Float> NON_NEGATIVE_FLOAT = com.mojang.serialization.Codec.floatRange(0.0F, Float.MAX_VALUE);
    *///?}

    /// Teleports within/into `level`, setting position, velocity and rotation. Returns the entity after the move.
    public static @Nullable Entity teleport(Entity entity, ServerLevel level, net.minecraft.world.phys.Vec3 pos,
                                            net.minecraft.world.phys.Vec3 velocity, float yRot, float xRot) {
        //? if >=1.21.2 {
        return entity.teleport(new net.minecraft.world.level.portal.TeleportTransition(level, pos, velocity, yRot, xRot,
                net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
        //?} else {
        /*return entity.changeDimension(new net.minecraft.world.level.portal.DimensionTransition(level, pos, velocity, yRot, xRot,
                net.minecraft.world.level.portal.DimensionTransition.DO_NOTHING));
        *///?}
    }

    /// Teleports to `pos` keeping the entity's current rotation and velocity (how ender pearls move players).
    public static @Nullable Entity teleportKeepMotion(Entity entity, ServerLevel level, net.minecraft.world.phys.Vec3 pos) {
        //? if >=1.21.2 {
        return entity.teleport(new net.minecraft.world.level.portal.TeleportTransition(level, pos, net.minecraft.world.phys.Vec3.ZERO, 0.0F, 0.0F,
                net.minecraft.world.entity.Relative.union(net.minecraft.world.entity.Relative.ROTATION, net.minecraft.world.entity.Relative.DELTA),
                net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
        //?} else {
        /*return teleport(entity, level, pos, entity.getDeltaMovement(), entity.getYRot(), entity.getXRot());
        *///?}
    }

    /// Entity#hurtOrSimulate (1.21.2+): real damage on the server, prediction on the client.
    public static boolean hurtOrSimulate(Entity entity, DamageSource source, float amount) {
        //? if >=1.21.2 {
        return entity.hurtOrSimulate(source, amount);
        //?} else {
        /*return entity.hurt(source, amount);
        *///?}
    }

    /// Knocks down a raised shield like an axe does (on cooldown, lowered, with the shield-break sound). False if the
    /// entity isn't blocking.
    public static boolean breakShield(net.minecraft.world.entity.LivingEntity entity) {
        if (!entity.isBlocking()) return false;
        //? if >=1.21.4 {
        ItemStack shield = entity.getItemBlockingWith();
        //?} else {
        /*ItemStack shield = entity.getUseItem();
        *///?}
        if (shield == null) return false;
        if (entity instanceof net.minecraft.world.entity.player.Player player) {
            //? if >=1.21.2 {
            player.getCooldowns().addCooldown(shield, SHIELD_BREAK_TICKS);
            //?} else {
            /*player.getCooldowns().addCooldown(shield.getItem(), SHIELD_BREAK_TICKS);
            *///?}
        }
        entity.stopUsingItem();
        //? if >=1.21.5 {
        /*net.minecraft.sounds.SoundEvent sound = net.minecraft.sounds.SoundEvents.SHIELD_BREAK.value();
        *///?} else {
        net.minecraft.sounds.SoundEvent sound = net.minecraft.sounds.SoundEvents.SHIELD_BREAK;
        //?}
        entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(), sound, net.minecraft.sounds.SoundSource.PLAYERS,
                0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
        return true;
    }

    /// Ticks a shield knocked down by breakShield stays unusable (an axe's 5 seconds).
    public static final int SHIELD_BREAK_TICKS = 100;

    /// Stands in for the world-border bounce check on versions without it (projectiles bounce from 1.21.2 on).
    public static final boolean WORLD_BORDER_BOUNCE_UNSUPPORTED = false;

    /// Charged projectiles holding the given stack (stored as an ItemStackTemplate from 26.1 on).
    public static net.minecraft.world.item.component.ChargedProjectiles chargedProjectiles(ItemStack stack) {
        //? if >=26.1 {
        /*return net.minecraft.world.item.component.ChargedProjectiles.ofNonEmpty(List.of(stack));
        *///?} else {
        return net.minecraft.world.item.component.ChargedProjectiles.of(stack);
        //?}
    }

    /// Charged projectiles holding the given stacks (stored as ItemStackTemplates from 26.1 on).
    public static net.minecraft.world.item.component.ChargedProjectiles chargedProjectiles(List<ItemStack> stacks) {
        //? if >=26.1 {
        /*return net.minecraft.world.item.component.ChargedProjectiles.ofNonEmpty(stacks);
        *///?} else {
        return net.minecraft.world.item.component.ChargedProjectiles.of(stacks);
        //?}
    }

    /// Whether an entity's type is in the tag (Entity#is from 26.1 on).
    public static boolean isType(Entity entity, net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> tag) {
        //? if >=26.1 {
        /*return entity.is(tag);
        *///?} else {
        return entity.getType().is(tag);
        //?}
    }

    /// Item break particles for a stack (built from an ItemStackTemplate from 26.1 on).
    public static net.minecraft.core.particles.ItemParticleOption itemParticle(ItemStack stack) {
        //? if >=26.1 {
        /*return new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM, net.minecraft.world.item.ItemStackTemplate.fromNonEmptyStack(stack));
        *///?} else {
        return new net.minecraft.core.particles.ItemParticleOption(net.minecraft.core.particles.ParticleTypes.ITEM, stack);
        //?}
    }
}
