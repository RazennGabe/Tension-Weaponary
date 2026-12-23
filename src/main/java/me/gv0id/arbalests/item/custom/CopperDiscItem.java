package me.gv0id.arbalests.item.custom;

import me.gv0id.arbalests.util.Compat;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.ARGB;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.JukeboxPlayable;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import com.google.common.collect.Lists;
import me.gv0id.arbalests.entity.projectile.MusicDiscEntity;
import me.gv0id.arbalests.item.ModItems;
import me.gv0id.arbalests.particle.ModParticles;
import me.gv0id.arbalests.particle.RibbonTrailEffect;
import me.gv0id.arbalests.registry.tag.ModItemTypeTags;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class CopperDiscItem extends Item {
    public static Predicate<ItemStack> DISCS = stack -> stack.is(ModItemTypeTags.DISCS);
    public float POWER = 1.0F;
    /// A thrown disc starts this far out in front of the thrower's eyes (blocks), clear of them and their swing.
    public static final double THROW_AHEAD = 1.2;
    public final int AMOUNT = 1;


    public CopperDiscItem(Properties settings) {
        super(settings);
    }

    private static void tieSound(Player player) {
        player.playSound(net.minecraft.sounds.SoundEvents.LODESTONE_COMPASS_LOCK, 1.0F, 1.0F);
    }

    public static boolean isCharged(ItemStack stack) {
        return !Objects.requireNonNull(stack.get(DataComponents.CHARGED_PROJECTILES)).isEmpty();
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack stack, Slot slot, ClickAction clickType, Player player){
        // A Cosmic Disc right clicked onto a recovery compass ties it to itself (its owner's)
        if (clickType == ClickAction.SECONDARY && me.gv0id.arbalests.entity.projectile.CosmicDiscs.is(stack)
                && me.gv0id.arbalests.entity.projectile.CosmicDiscs.ownedBy(stack, player)
                && me.gv0id.arbalests.entity.projectile.CosmicDiscs.compassFor(slot.getItem())) {
            ItemStack compasses = slot.getItem();
            if (compasses.getCount() == 1) {
                me.gv0id.arbalests.entity.projectile.CosmicDiscs.makeCompass(compasses, stack);
                slot.setChanged();
            } else {
                ItemStack one = compasses.split(1);
                me.gv0id.arbalests.entity.projectile.CosmicDiscs.makeCompass(one, stack);
                if (!player.getInventory().add(one)) player.level().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), one));
                slot.setChanged();
            }
            tieSound(player);
            return true;
        }
        // (a Cosmic or Revengeful Disc takes no music disc)
        if (me.gv0id.arbalests.entity.projectile.CosmicDiscs.isBound(stack)) return super.overrideStackedOnOther(stack, slot, clickType, player);
        ChargedProjectiles chargedProjectilesComponent = stack.get(DataComponents.CHARGED_PROJECTILES);
        ItemStack slotStack = slot.getItem();
        if (chargedProjectilesComponent == null || chargedProjectilesComponent.isEmpty()) {

            if (clickType.equals(ClickAction.SECONDARY) && !slotStack.isEmpty() && DISCS.test(slotStack)){
                stack.set(DataComponents.CHARGED_PROJECTILES,Compat.chargedProjectiles(slot.remove(1)));
                return true;
            }

            return super.overrideStackedOnOther(stack,slot,clickType,player);
        }

        if (!slotStack.isEmpty()) return super.overrideStackedOnOther(stack,slot,clickType,player);

        if (clickType.equals(ClickAction.SECONDARY)){
            ArrayList<ItemStack> stackList = new ArrayList<>(me.gv0id.arbalests.util.Compat.items(chargedProjectilesComponent));
            slot.safeInsert(stackList.removeFirst());

            stack.set(DataComponents.CHARGED_PROJECTILES, Compat.chargedProjectiles(stackList));

            return true;
        }
        return super.overrideStackedOnOther(stack,slot,clickType,player);
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack otherStack, Slot slot, ClickAction clickType, Player player, SlotAccess cursorStackReference){
        // A recovery compass right clicked onto a Cosmic Disc is tied to it (its owner's)
        if (clickType == ClickAction.SECONDARY && me.gv0id.arbalests.entity.projectile.CosmicDiscs.is(stack)
                && me.gv0id.arbalests.entity.projectile.CosmicDiscs.ownedBy(stack, player)
                && me.gv0id.arbalests.entity.projectile.CosmicDiscs.compassFor(otherStack)) {
            if (otherStack.getCount() == 1) {
                me.gv0id.arbalests.entity.projectile.CosmicDiscs.makeCompass(otherStack, stack);
            } else {
                ItemStack one = otherStack.split(1);
                me.gv0id.arbalests.entity.projectile.CosmicDiscs.makeCompass(one, stack);
                if (!player.getInventory().add(one)) player.level().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), one));
            }
            tieSound(player);
            return true;
        }
        if ((clickType == ClickAction.PRIMARY) || otherStack.isEmpty() || me.gv0id.arbalests.entity.projectile.CosmicDiscs.isBound(stack)) return false;

        if (DISCS.test(otherStack)) {
            int siz = me.gv0id.arbalests.util.Compat.items(Objects.requireNonNull(stack.get(DataComponents.CHARGED_PROJECTILES))).size();
            if (siz < AMOUNT) {
                ChargedProjectiles chargedProjectilesComponent = stack.getOrDefault(DataComponents.CHARGED_PROJECTILES,ChargedProjectiles.EMPTY);
                List<ItemStack> list = new ArrayList<>(List.copyOf(me.gv0id.arbalests.util.Compat.items(chargedProjectilesComponent)));
                
                list.add(otherStack.split(1));
                stack.set(DataComponents.CHARGED_PROJECTILES,Compat.chargedProjectiles(list));

                return true;
            }
        }
        return false;
    }

    //? if >=1.21.2 {
    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        return this.throwDisc(world, user, hand);
    }
    //?} else {
    /*@Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        return new net.minecraft.world.InteractionResultHolder<>(this.throwDisc(world, user, hand), user.getItemInHand(hand));
    }
    *///?}

    private InteractionResult throwDisc(Level world, Player user, InteractionHand hand) {
        ItemStack itemStack = user.getItemInHand(hand);
        if (me.gv0id.arbalests.entity.projectile.CosmicDiscs.is(itemStack)
                && !me.gv0id.arbalests.entity.projectile.CosmicDiscs.ownedBy(itemStack, user)) {
            // Someone else's Cosmic Disc won't be thrown: it goes through a portal to its owner
            if (world instanceof ServerLevel serverWorld) {
                me.gv0id.arbalests.entity.projectile.CosmicDiscs.portalAway(serverWorld, user.getEyePosition(), itemStack.copy());
            }
            itemStack.setCount(0);
            return InteractionResult.CONSUME;
        }
        // (a Cosmic Disc is one of a kind: even in creative it leaves the hand, so it can't be copied)
        boolean cosmic = me.gv0id.arbalests.entity.projectile.CosmicDiscs.is(itemStack);
        if (user.isCreative() && !cosmic){
            itemStack.set(DataComponents.INTANGIBLE_PROJECTILE, Unit.INSTANCE);
        }
        world.playSound(
                null, user.getX(), user.getY(), user.getZ(), net.minecraft.sounds.SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.5F, 0.4F / (world.getRandom().nextFloat() * 0.4F + 0.8F)
        );
        // With a quiet bell under it
        world.playSound(
                null, user.getX(), user.getY(), user.getZ(), me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_THROW, SoundSource.PLAYERS, 0.25F, 1.0F / (world.getRandom().nextFloat() * 0.2F + 0.9F)
        );
        if (world instanceof ServerLevel serverWorld) {
            ItemStack thrown = user.isCreative() && !cosmic ? itemStack : itemStack.copyWithCount(1);
            // (a Revengeful Disc thrown by the one it was taken from doesn't come back: it stops where it lands)
            boolean comesBack = !user.getUUID().equals(me.gv0id.arbalests.entity.projectile.CosmicDiscs.previousOwner(thrown));
            Compat.spawnProjectile(new MusicDiscEntity(serverWorld, user, thrown, 3, comesBack, true), serverWorld, thrown,
                    disc -> {
                        disc.shootFromRotation(user, user.getXRot(), user.getYRot(), 0.0F, POWER, 2.0F);
                        disc.startAhead(user, THROW_AHEAD);
                    });
        }

        user.awardStat(Stats.ITEM_USED.get(this));
        if (cosmic) itemStack.shrink(1);
        else itemStack.consume(1, user);
        return InteractionResult.CONSUME;
    }

    /// Anyone but its owner holding a Cosmic Disc loses it through a portal to its owner.
    //? if >=1.21.5 {
    /*@Override
    public void inventoryTick(ItemStack stack, ServerLevel world, net.minecraft.world.entity.Entity entity, @org.jetbrains.annotations.Nullable net.minecraft.world.entity.EquipmentSlot slot) {
        super.inventoryTick(stack, world, entity, slot);
        this.cosmicHeld(stack, world, entity);
    }
    *///?} else {
    @Override
    public void inventoryTick(ItemStack stack, Level world, net.minecraft.world.entity.Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, world, entity, slot, selected);
        this.cosmicHeld(stack, world, entity);
    }
    //?}

    private void cosmicHeld(ItemStack stack, Level world, net.minecraft.world.entity.Entity entity) {
        if (!(world instanceof ServerLevel serverWorld) || !(entity instanceof Player player)) return;
        if (!me.gv0id.arbalests.entity.projectile.CosmicDiscs.is(stack)) return;
        if (!me.gv0id.arbalests.entity.projectile.CosmicDiscs.ownedBy(stack, player)) {
            me.gv0id.arbalests.entity.projectile.CosmicDiscs.portalAway(serverWorld, player.getEyePosition(), stack.copy());
            stack.setCount(0);
        } else if (!me.gv0id.arbalests.entity.projectile.CosmicDiscs.claimed(serverWorld.getServer(), stack)) {
            // Its owner claimed another: this one drops out, inactive
            MusicDiscEntity disc = new MusicDiscEntity(serverWorld, player, stack.copy(), 0, false, true);
            disc.setPos(player.getX(), player.getY() + 0.5, player.getZ());
            disc.becomeInert();
            disc.untilOwnerLeaves = true;
            serverWorld.addFreshEntity(disc);
            stack.setCount(0);
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        BlockPos blockPos = context.getClickedPos();
        ItemStack itemStack = context.getItemInHand();
        Block block = world.getBlockState(blockPos).getBlock();

        if (!(block instanceof JukeboxBlock) || !(world.getBlockEntity(blockPos) instanceof JukeboxBlockEntity jukeboxBlockEntity) || me.gv0id.arbalests.entity.projectile.CosmicDiscs.isBound(itemStack)) {
            return InteractionResult.PASS;
        }
        ChargedProjectiles chargedProjectilesComponent = itemStack.get(DataComponents.CHARGED_PROJECTILES);
        if ( world.getBlockState(blockPos).getValue(JukeboxBlock.HAS_RECORD) ){
            assert chargedProjectilesComponent != null;
            if (chargedProjectilesComponent.isEmpty()){
                ItemStack stack = jukeboxBlockEntity.getTheItem();
                ArrayList<ItemStack> list = new ArrayList<>();
                list.add(stack);
                itemStack.set(DataComponents.CHARGED_PROJECTILES,Compat.chargedProjectiles(list));
                jukeboxBlockEntity.removeTheItem();
                world.setBlock(
                        blockPos,
                        world.getBlockState(blockPos).setValue(JukeboxBlock.HAS_RECORD, Boolean.FALSE),
                        Block.UPDATE_CLIENTS
                );
                return InteractionResult.SUCCESS;
            }
            else {
                jukeboxBlockEntity.popOutTheItem();
            }
        }
        if (itemStack.is(ModItems.COPPER_DISC)) {
            if (chargedProjectilesComponent != null && !chargedProjectilesComponent.isEmpty()){
                ArrayList<ItemStack> list = new ArrayList<>(me.gv0id.arbalests.util.Compat.items(chargedProjectilesComponent));
                jukeboxBlockEntity.setSongItemWithoutPlaying(list.removeFirst());
                jukeboxBlockEntity.tryForcePlaySong();
                world.setBlock(
                        blockPos,
                        world.getBlockState(blockPos).setValue(JukeboxBlock.HAS_RECORD, Boolean.TRUE),
                        Block.UPDATE_CLIENTS
                );
                itemStack.set(DataComponents.CHARGED_PROJECTILES, Compat.chargedProjectiles(list));
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    //? if >=1.21.5 {
    /*@Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> consumer, TooltipFlag type) {
        List<Component> tooltip = new java.util.ArrayList<>();
        this.addTooltip(stack, context, tooltip, type);
        tooltip.forEach(consumer);
    }
    *///?} else {
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag type) {
        this.addTooltip(stack, context, tooltip, type);
    }
    //?}

    private void addTooltip(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag type) {
        // (a Cosmic or Revengeful Disc takes no music disc: nothing to say about one)
        if (me.gv0id.arbalests.entity.projectile.CosmicDiscs.isBound(stack)) return;
        ChargedProjectiles chargedProjectilesComponent = stack.get(DataComponents.CHARGED_PROJECTILES);
        if (!isCharged(stack)){
            tooltip.add(Component.translatable("item.arbalests.copper_disc.right_click_request").withStyle(ChatFormatting.GRAY));

            assert chargedProjectilesComponent != null;
            if (!me.gv0id.arbalests.util.Compat.items(chargedProjectilesComponent).isEmpty())
                tooltip.add(CommonComponents.SPACE);
        }

        if (chargedProjectilesComponent != null && !chargedProjectilesComponent.isEmpty()) {
            List<ItemStack> itemList = me.gv0id.arbalests.util.Compat.items(chargedProjectilesComponent);
            if (AMOUNT > 1){
                tooltip.add(Component.translatable("item.arbalests.copper_disc.music").withStyle(ChatFormatting.DARK_PURPLE));
            }

            for (ItemStack itemStack : itemList){
                if (type.isAdvanced()) {
                    List<Component> list = Lists.newArrayList();
                    Compat.addStackDetails(itemStack, context, list, type);
                    if (!list.isEmpty()) {
                        list.replaceAll(text -> Component.literal("").append(text).withStyle(ChatFormatting.GRAY));
                        tooltip.addAll(list);
                    }
                }
                else {
                    // The song's name (such as "C418 - cat"); a loaded item that isn't a disc shows its own name
                    Component name = Compat.songName(itemStack, context).<Component>map(song -> song.copy())
                            .orElseGet(() -> itemStack.getHoverName().copy());
                    tooltip.add(name.copy().withStyle(ChatFormatting.BLUE));
                }
            }
        }
    }



    public static Music getMusic(ItemStack stack){
        if (stack == null) return Music.NONE;
        for (Music music : Music.values()){
            if (stack.is(music.getItem())){
                return music;
            }
        }
        return Music.NONE;
    }

    public enum Music implements StringRepresentable {
        NONE(null, ModParticles.COPPER_DISC_TRAIL),
        D13(Items.MUSIC_DISC_13, ModParticles.D13_TRAIL),
        D11(Items.MUSIC_DISC_11, ARGB.colorFromFloat(1F,0.533F,0.533F,0.533F)),
        D_BLOCKS(Items.MUSIC_DISC_BLOCKS, ARGB.colorFromFloat(1F,0.886F,0.329F,0.231F)),
        D_CAT(Items.MUSIC_DISC_CAT, ARGB.colorFromFloat(1F,0.298F,1F,0F)),
        D_5(Items.MUSIC_DISC_5, ModParticles.D5_TRAIL),
        D_CHIRP(Items.MUSIC_DISC_CHIRP, ModParticles.CHIRP_TRAIL),
        D_CREATOR(Items.MUSIC_DISC_CREATOR, ModParticles.CREATOR_TRAIL),
        D_CREATOR_MUSIC_BOX(Items.MUSIC_DISC_CREATOR_MUSIC_BOX, ModParticles.CREATOR_MUSIC_BOX_TRAIL),
        D_FAR(Items.MUSIC_DISC_FAR, ModParticles.FAR_TRAIL),
        D_MALL(Items.MUSIC_DISC_MALL, ARGB.colorFromFloat(1F,0.603F,0.458F,1F)),
        D_MELLOHI(Items.MUSIC_DISC_MELLOHI, ModParticles.MELLOHI_TRAIL),
        D_OTHERSIDE(Items.MUSIC_DISC_OTHERSIDE, ModParticles.OTHERSIDE_TRAIL),
        D_PIGSTEP(Items.MUSIC_DISC_PIGSTEP, ModParticles.PIGSTEP_TRAIL),
        D_PRECIPICE(Items.MUSIC_DISC_PRECIPICE, ModParticles.PRECIPICE_TRAIL),
        D_RELIC(Items.MUSIC_DISC_RELIC, ModParticles.RELIC_TRAIL),
        D_STAL(Items.MUSIC_DISC_STAL, ARGB.colorFromFloat(1F,0F,0F,0F)),
        D_STRAD(Items.MUSIC_DISC_STRAD, ARGB.colorFromFloat(1F,1F,1F,1F)),
        D_WAIT(Items.MUSIC_DISC_WAIT, ARGB.colorFromFloat(1F,0.282F,0.454F,0.701F)),
        D_WARD(Items.MUSIC_DISC_WARD, ModParticles.WARD_TRAIL);

        public static final EnumCodec<Music> CODEC = StringRepresentable.fromEnum(Music::values);

        final Item item;
        ParticleType<me.gv0id.arbalests.particle.RibbonTrailEffect> particleType = ModParticles.GENERIC_DISC_TRAIL;
        int color = ARGB.colorFromFloat(1F,1F, 1F, 1F);

        Music(Item item){
            this.item = item;
        }

        Music(Item item, int color){
            this.item = item;
            this.color = color;
        }

        Music(Item item, ParticleType<me.gv0id.arbalests.particle.RibbonTrailEffect> particleType) {
            this.item = item;
            this.particleType = particleType;
        }

        Music(Item item, ParticleType<me.gv0id.arbalests.particle.RibbonTrailEffect> particleType, int color){
            this.item = item;
            this.particleType = particleType;
            this.color = color;
        }

        public Item getItem() {
            return item;
        }
        public ParticleType<RibbonTrailEffect> getParticleType() { return particleType; }
        public int getColor() { return color; }

        /// The disc's colour for its effects (rings): its trail colour, or for a textured trail, the average colour of
        /// that texture (brightened).
        public int getAccentColor() {
            return switch (this) {
                case NONE -> ARGB.colorFromFloat(1F, 0.925F, 0.356F, 0.178F);
                case D13 -> ARGB.colorFromFloat(1F, 0.694F, 0.650F, 0.406F);
                case D_5 -> ARGB.colorFromFloat(1F, 0.278F, 0.822F, 0.795F);
                case D_CHIRP -> ARGB.colorFromFloat(1F, 0.894F, 0.206F, 0.217F);
                case D_CREATOR -> ARGB.colorFromFloat(1F, 0.578F, 0.645F, 0.455F);
                case D_CREATOR_MUSIC_BOX -> ARGB.colorFromFloat(1F, 0.837F, 0.482F, 0.263F);
                case D_FAR -> ARGB.colorFromFloat(1F, 0.366F, 0.782F, 0.318F);
                case D_MELLOHI -> ARGB.colorFromFloat(1F, 0.607F, 0.406F, 0.694F);
                case D_OTHERSIDE -> ARGB.colorFromFloat(1F, 0.370F, 0.730F, 0.629F);
                case D_PIGSTEP -> ARGB.colorFromFloat(1F, 0.944F, 0.425F, 0.156F);
                case D_PRECIPICE -> ARGB.colorFromFloat(1F, 0.610F, 0.587F, 0.490F);
                case D_RELIC -> ARGB.colorFromFloat(1F, 0.571F, 0.554F, 0.529F);
                case D_WARD -> ARGB.colorFromFloat(1F, 0.454F, 0.743F, 0.357F);
                // A black ring would vanish against most things
                case D_STAL -> ARGB.colorFromFloat(1F, 0.25F, 0.25F, 0.25F);
                default -> this.color;
            };
        }

        @Override
        public String getSerializedName() {
            if (this.item == null) {
                return "none";
            }
            return (item.toString().split(":"))[1];
        }
    }
}
