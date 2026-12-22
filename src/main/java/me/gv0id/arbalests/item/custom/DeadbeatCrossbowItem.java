package me.gv0id.arbalests.item.custom;

import me.gv0id.arbalests.util.Compat;
import com.google.common.collect.Lists;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.components.ModDataComponentTypes;
import me.gv0id.arbalests.components.type.ArbalestCooldown;
import me.gv0id.arbalests.components.type.ChargeValueComponent;
import me.gv0id.arbalests.components.type.DeadbeatCrossbowCharging;
import me.gv0id.arbalests.effect.ModEffects;
import me.gv0id.arbalests.enchantment.ModEnchantments;
import me.gv0id.arbalests.entity.projectile.*;
import me.gv0id.arbalests.helper.EntityInterface;
import me.gv0id.arbalests.item.ModItems;
import me.gv0id.arbalests.registry.tag.ModItemTypeTags;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

public class DeadbeatCrossbowItem extends ProjectileWeaponItem {
    public static final int ROUND = 1;
    public static final int AMMO = 3;
    private static final float DEFAULT_PULL_TIME = 3.0F;
    public static final int ENTITY_RANGE = 8;
    private static final CrossbowItem.ChargingSounds DEFAULT_LOADING_SOUNDS = new CrossbowItem.ChargingSounds(
            Optional.of(SoundEvents.CROSSBOW_LOADING_START),
            Optional.of(SoundEvents.CROSSBOW_LOADING_MIDDLE),
            Optional.of(SoundEvents.CROSSBOW_LOADING_END)
    );

    public DeadbeatCrossbowItem(Properties settings) {
        super(settings);
    }

    // Getters
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - //

    // Offhand loaded projectiles
    @Override
    public Predicate<ItemStack> getSupportedHeldProjectiles() {
        return DEADBEAT_CROSSBOW_HELD_PROJECTILES;
    }

    // Inventory loaded projectiles
    @Override
    public Predicate<ItemStack> getAllSupportedProjectiles() { return ARROW_ONLY;}

    // Max use time in TICKS
    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return getPullTime(stack, user) + 3;
    }
    public static int getPullTime(ItemStack stack, LivingEntity user) {
        float f = EnchantmentHelper.modifyCrossbowChargingTime(stack, user, DEFAULT_PULL_TIME);
        return Mth.floor(f * 20.0F);
    }
    private static float getPullProgress(int useTicks, ItemStack stack, LivingEntity user) {
        float f = (float)useTicks / (float)getPullTime(stack, user);
        if (f > 1.0F) {
            f = 1.0F;
        }
        return f;
    }

    //? if neoforge {
    /*@Override
    public boolean supportsEnchantment(ItemStack stack, net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> enchantment) {
        return me.gv0id.arbalests.enchantment.ModEnchantments.isExtraDeadbeatEnchantment(enchantment) || super.supportsEnchantment(stack, enchantment);
    }
    *///?}

    //? if <1.21.2 {
    /*@Override
    public int getEnchantmentValue() {
        return 1;
    }
    *///?}

    @Override
    //? if >=1.21.2 {
    public net.minecraft.world.item.ItemUseAnimation getUseAnimation(ItemStack stack) {
        return net.minecraft.world.item.ItemUseAnimation.CROSSBOW;
    //?} else {
    /*public net.minecraft.world.item.UseAnim getUseAnimation(ItemStack stack) {
        return net.minecraft.world.item.UseAnim.CROSSBOW;
    *///?}
    }
    CrossbowItem.ChargingSounds getLoadingSounds(ItemStack stack) {
        return EnchantmentHelper.pickHighestLevel(stack, EnchantmentEffectComponents.CROSSBOW_CHARGING_SOUNDS)
                .orElse(DEFAULT_LOADING_SOUNDS);
    }

    @Override
    public int getDefaultProjectileRange() {
        return ENTITY_RANGE;
    }

    @Override
    protected int getDurabilityUse(ItemStack projectile) {
        return getProjectileData(projectile).getCrossbowDamage();
    }

    private static float getSoundPitch(RandomSource random, int index) {
        return index == 0 ? 1.0F : getSoundPitch((index & 1) == 1, random);
    }

    private static float getSoundPitch(boolean flag, RandomSource random) {
        float f = flag ? 0.63F : 0.43F;
        return 1.0F / (random.nextFloat() * 0.5F + 1.8F) + f;
    }

    public static int getAmmo(ItemStack stack){
        ItemEnchantments itemEnchantmentsComponent = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : itemEnchantmentsComponent.entrySet()){
            if (entry.getKey().is(ModEnchantments.BEGGARS_BACKFIRE)){
                return AMMO + (entry.getIntValue());
            }
        }
        return AMMO;
    }

    // Boolean Tests
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - //
    public static boolean isChamberFull(ItemStack stack){
        ChargeValueComponent chargeValueComponent = stack.getOrDefault(ModDataComponentTypes.CHARGE_VALUE, ChargeValueComponent.DEFAULT);
        return chargeValueComponent.points() >= getAmmo(stack);
    }
    public static boolean isNotLoaded(ItemStack stack){ return !stack.getOrDefault(ModDataComponentTypes.DEADBEAT_CROSSBOW_CHARGING_COMPONENT_TYPE, DeadbeatCrossbowCharging.DEFAULT).isLoaded(); }
    public static boolean isFullyCharged(ItemStack stack){ return stack.getOrDefault(ModDataComponentTypes.DEADBEAT_CROSSBOW_CHARGING_COMPONENT_TYPE,DeadbeatCrossbowCharging.DEFAULT).isFullyCharged(); }
    public static boolean isCharged(ItemStack stack) { return stack.getOrDefault(ModDataComponentTypes.DEADBEAT_CROSSBOW_CHARGING_COMPONENT_TYPE,DeadbeatCrossbowCharging.DEFAULT).isCharged(); }
    public static boolean isCharging(ItemStack stack) { return stack.getOrDefault(ModDataComponentTypes.DEADBEAT_CROSSBOW_CHARGING_COMPONENT_TYPE,DeadbeatCrossbowCharging.DEFAULT).isCharging(); }
    @Override
    public boolean useOnRelease(ItemStack stack) {
        return stack.is(this);
    }
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - //

    ///
    /// Function for charging - receives deadbeat crossbow ItemStack and item to be charged with
    /// returns if it was able to charge
    ///
    public boolean charge(ItemStack crossbow, ItemStack stack){
        return charge(crossbow, stack, true);
    }

    public boolean charge(ItemStack crossbow, ItemStack stack, boolean consume){
        // An empty stack cannot be encoded by the CHARGED_PROJECTILES codec: loading one kicks/crashes the player.
        if (stack.isEmpty() || !DEADBEAT_CROSSBOW_HELD_PROJECTILES.test(stack)) return false;
        ChargeValueComponent chargeValueComponent = crossbow.getOrDefault(ModDataComponentTypes.CHARGE_VALUE, ChargeValueComponent.DEFAULT);
        // Ammo + extras
        int ammo = getAmmo(crossbow);

        // Check if charge value is lower than max ammo
        if (chargeValueComponent.value() < ammo){
            Projectiles projectile = getProjectileData(stack);
            /*
                Check for if CHARGE POINTS (for projectiles that take more than one slot*) have space for the incoming projectile
             */
            if (chargeValueComponent.points() <= ammo - projectile.slots){
                // List of current
                ArrayList<ItemStack> stackList = new ArrayList<>(me.gv0id.arbalests.util.Compat.items(crossbow.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY)));

                // Add new stack to List of stacks
                stackList.add(consume ? stack.split(1) : stack.copyWithCount(1));

                crossbow.set(ModDataComponentTypes.CHARGE_VALUE,new ChargeValueComponent(
                        chargeValueComponent.value() + 1,
                        chargeValueComponent.points() + projectile.slots
                        )
                );

                // save new charge and change charging mode
                crossbow.set(DataComponents.CHARGED_PROJECTILES, Compat.chargedProjectiles(stackList));
                if (isChamberFull(crossbow))
                    crossbow.set(ModDataComponentTypes.DEADBEAT_CROSSBOW_CHARGING_COMPONENT_TYPE, DeadbeatCrossbowCharging.LOADED);
                else
                    crossbow.set(ModDataComponentTypes.DEADBEAT_CROSSBOW_CHARGING_COMPONENT_TYPE, DeadbeatCrossbowCharging.DEFAULT);
                return true;
            }
        }
        return false;
    }

    // Tick Functions
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - //
    //? if >=1.21.5 {
    /*@Override
    public void inventoryTick(ItemStack stack, net.minecraft.server.level.ServerLevel world, Entity entity, @Nullable net.minecraft.world.entity.EquipmentSlot equipmentSlot) {
        super.inventoryTick(stack, world, entity, equipmentSlot);
        this.tickInInventory(stack, world, entity, -1, equipmentSlot == net.minecraft.world.entity.EquipmentSlot.MAINHAND);
    }
    *///?} else {
    @Override
    public void inventoryTick(ItemStack stack, Level world, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, world, entity, slot, selected);
        this.tickInInventory(stack, world, entity, slot, selected);
    }
    //?}

    private void tickInInventory(ItemStack stack, Level world, Entity entity, int slot, boolean selected) {

        // Beggar's Mode
        if (!world.isClientSide() && beggarsShoot(stack) && entity instanceof LivingEntity livingEntity && isCharged(stack)){
            beggarsShootAll(livingEntity.level(), livingEntity, livingEntity.getUsedItemHand(), stack, 10.0F, null);
        }

        // Tick selected projectile
        if (selected && entity instanceof LivingEntity livingEntity && isCharged(stack)){
            List<ItemStack> list = me.gv0id.arbalests.util.Compat.items(stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY));
            if(!list.isEmpty()){
                ItemStack stk = list.getFirst();
                Projectiles proj = getProjectileData(stk);
                if (proj.doTick()){
                    proj.tickInterface.tick(world,livingEntity,stack,slot);
                }
            }
        }
    }

    // Use-ish functions
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - //
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack otherStack, Slot slot, ClickAction clickType, Player player, SlotAccess cursorStackReference){
        if ((clickType == ClickAction.PRIMARY) || otherStack.isEmpty()) return false;

        if (DEADBEAT_CROSSBOW_HELD_PROJECTILES.test(otherStack)) {
            // Calls default charge function
            return charge(stack, otherStack);
        }

        // Charge discs into Copper Disc
        if (otherStack.is(ModItemTypeTags.DISCS)){
            ChargedProjectiles chargedProjectilesComponent = stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
            ArrayList<ItemStack> projStackList = new ArrayList<>(me.gv0id.arbalests.util.Compat.items(chargedProjectilesComponent));
            if (!projStackList.isEmpty()){

                int i = 0;
                // For each Projectile
                for (ItemStack stk : projStackList){
                    // Check if it is a CopperDisc
                    if(stk.is(ModItems.COPPER_DISC)){

                        if (me.gv0id.arbalests.util.Compat.items(stk.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY)).isEmpty()){
                            // Add disc to CopperDisc if it is empty
                            stk.set(DataComponents.CHARGED_PROJECTILES, Compat.chargedProjectiles(otherStack.split(1)));
                            projStackList.set(i, stk);
                            // Add CopperDisc to Crossbow
                            stack.set(DataComponents.CHARGED_PROJECTILES, Compat.chargedProjectiles(projStackList));
                            return true;
                        }
                        i++;
                    }
                }
            }
        }
        return false;
    }

    //? if >=1.21.2 {
    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        return this.useCrossbow(world, user, hand);
    }
    //?} else {
    /*@Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        return new net.minecraft.world.InteractionResultHolder<>(this.useCrossbow(world, user, hand), user.getItemInHand(hand));
    }
    *///?}

    private InteractionResult useCrossbow(Level world, Player user, InteractionHand hand) {
        ItemStack itemStack = user.getItemInHand(hand);

        if(Compat.isOnCooldown(user, itemStack))
            return InteractionResult.FAIL;

        ChargedProjectiles chargedProjectilesComponent = itemStack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
        List<ItemStack> loadedProjectiles = me.gv0id.arbalests.util.Compat.items(chargedProjectilesComponent);

        // Fire the next loaded projectile
        if (!loadedProjectiles.isEmpty() && isCharged(itemStack)) {
            ItemStack firstProjectile = loadedProjectiles.getFirst();
            Projectiles selected = getProjectileData(firstProjectile);

            this.shootAll(world, user, hand, itemStack, selected.getSpeed(), 1.0F, null);

            // ------------------------------------------ //
            // Cooldown Manager
            // Uses the list captured *before* shooting so that client and server take the same branch.
            if (loadedProjectiles.size() < 2) {
                // Last shot: full reload cooldown
                float seconds = itemStack.getOrDefault(ModDataComponentTypes.ARBALEST_COOLDOWN, DEFAULT_COOLDOWN).seconds();
                applyCooldown(itemStack, user, seconds);
                itemStack.set(ModDataComponentTypes.DEADBEAT_CROSSBOW_CHARGING_COMPONENT_TYPE, DeadbeatCrossbowCharging.DEFAULT);
            }
            else {
                float cooldown = applyCooldownEnchantments(itemStack, selected.cooldown);
                if (cooldown > 0) {
                    applyCooldown(itemStack, user, cooldown);
                }
                itemStack.set(ModDataComponentTypes.DEADBEAT_CROSSBOW_CHARGING_COMPONENT_TYPE, DeadbeatCrossbowCharging.CHARGED);
            }
            // ------------------------------------------ //
            return InteractionResult.SUCCESS;
        } else if (!user.getProjectile(itemStack).isEmpty() || !loadedProjectiles.isEmpty()) {
            // ------------------------------------------ //
            // Cooldown Manager
            Compat.clearCooldown(itemStack);
            // ------------------------------------------ //
            itemStack.set(ModDataComponentTypes.DEADBEAT_CROSSBOW_CHARGING_COMPONENT_TYPE, DeadbeatCrossbowCharging.CHARGING);
            user.startUsingItem(hand);
            return InteractionResult.CONSUME;
        } else {
            itemStack.set(ModDataComponentTypes.DEADBEAT_CROSSBOW_CHARGING_COMPONENT_TYPE, DeadbeatCrossbowCharging.DEFAULT);
            return InteractionResult.FAIL;
        }
    }

    private static final ArbalestCooldown DEFAULT_COOLDOWN = new ArbalestCooldown(0.5F);

    /// Starts the crossbow's cooldown for the user.
    private static void applyCooldown(ItemStack stack, LivingEntity user, float seconds) {
        Compat.addCooldown(user, stack, seconds);
    }

    /// Fast Ball adds cooldown, Slow Ball reduces it.
    private static float applyCooldownEnchantments(ItemStack stack, float cooldown) {
        ItemEnchantments itemEnchantmentsComponent = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : itemEnchantmentsComponent.entrySet()){
            if (entry.getKey().is(ModEnchantments.FAST_BALL)){
                cooldown += 0.5F + (0.4F * entry.getIntValue());
            } else if (entry.getKey().is(ModEnchantments.SLOW_BALL)){
                cooldown *= Math.max(0.1F ,0.5F - (0.01F * entry.getIntValue()));
            }
        }
        return cooldown;
    }

    @Override
    public void onUseTick(Level world, LivingEntity user, ItemStack stack, int remainingUseTicks) {

        if (!world.isClientSide()) {

            if (user instanceof Player player && Compat.isOnCooldown(player, stack)){
                return;
            }

            CrossbowItem.ChargingSounds loadingSounds = this.getLoadingSounds(stack);
            int pullTime = Math.max(getPullTime(stack, user), 1);
            int useTicks = stack.getUseDuration(user) - remainingUseTicks;
            float f = (float) useTicks / (float) pullTime;
            float prev = (float) (useTicks - 1) / (float) pullTime;
            float s = (float) stack.getOrDefault(ModDataComponentTypes.CHARGE_VALUE, ChargeValueComponent.DEFAULT).value();

            // Load charge everytime TICKS PASSED % is greater than AMMO %
            if ( s < getAmmo(stack) && f >= (( s + 1F)/getAmmo(stack))){
                boolean creative = user instanceof Player player && player.hasInfiniteMaterials();
                ItemStack ammo = user.getProjectile(stack);
                if (charge(stack, ammo, !creative)){
                    stack.set(ModDataComponentTypes.DEADBEAT_CROSSBOW_CHARGING_COMPONENT_TYPE, DeadbeatCrossbowCharging.CHARGING);
                    loadingSounds.end()
                            .ifPresent(sound -> world.playSound(null, user.getX(), user.getY(), user.getZ(), sound.value(), SoundSource.PLAYERS, 1.0F, 0.5F + (f/2)));
                }
            }

            // Threshold crossings are derived from the use time, so no state is shared between players.
            if (prev < 0.1F && f >= 0.1F) {
                loadingSounds.start()
                        .ifPresent(sound -> world.playSound(null, user.getX(), user.getY(), user.getZ(), sound.value(), SoundSource.PLAYERS, 0.5F, 1.0F));
            }

            if (prev < 0.5F && f >= 0.5F) {
                loadingSounds.mid()
                        .ifPresent(sound -> world.playSound(null, user.getX(), user.getY(), user.getZ(), sound.value(), SoundSource.PLAYERS, 0.5F, 1.0F));
            }
        }
    }

    //? if >=1.21.2 {
    @Override
    public boolean releaseUsing(ItemStack stack, Level world, LivingEntity user, int remainingUseTicks) {
        return this.releaseCrossbow(stack, user, remainingUseTicks);
    }
    //?} else {
    /*@Override
    public void releaseUsing(ItemStack stack, Level world, LivingEntity user, int remainingUseTicks) {
        this.releaseCrossbow(stack, user, remainingUseTicks);
    }
    *///?}

    private boolean releaseCrossbow(ItemStack stack, LivingEntity user, int remainingUseTicks) {
        int i = this.getUseDuration(stack, user) - remainingUseTicks;
        float f = getPullProgress(i, stack, user);
        float s = (float) stack.getOrDefault(ModDataComponentTypes.CHARGE_VALUE, ChargeValueComponent.DEFAULT).points();
        // Testing if it can charge the crossbow
        if (f >= (s/getAmmo(stack)) && s >= 1)
        {
            // Creating cooldown with each ammo loaded
            float cooldown = 0.1F;
            for (ItemStack st : me.gv0id.arbalests.util.Compat.items(stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY))){
                cooldown += getProjectileData(st).cooldown;
            }
            if (cooldown > 8.0F)
                cooldown = 8.0F;

            cooldown = applyCooldownEnchantments(stack, cooldown);

            stack.set(ModDataComponentTypes.ARBALEST_COOLDOWN,new ArbalestCooldown(cooldown));
            // - - -
            // Setting charge type to CHARGED
            if (stack.getOrDefault(ModDataComponentTypes.CHARGE_VALUE, ChargeValueComponent.DEFAULT).points() >= getAmmo(stack))
                stack.set(ModDataComponentTypes.DEADBEAT_CROSSBOW_CHARGING_COMPONENT_TYPE,DeadbeatCrossbowCharging.FULLYCHARGED);
            else
                stack.set(ModDataComponentTypes.DEADBEAT_CROSSBOW_CHARGING_COMPONENT_TYPE,DeadbeatCrossbowCharging.CHARGED);
            return true;
        }
        // Setting charge type to DEFAULT ( could not charge crossbow )
        stack.set(ModDataComponentTypes.DEADBEAT_CROSSBOW_CHARGING_COMPONENT_TYPE,DeadbeatCrossbowCharging.DEFAULT);
        return false;
    }

    // Shoot Functions
    // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - //

    public boolean beggarsShoot(ItemStack crossbow){
        ArrayList<Holder<Enchantment>> enchants = new ArrayList<>(crossbow.getEnchantments().keySet());
        for (Holder<Enchantment> echantment : enchants){
            if (echantment.is(ModEnchantments.BEGGARS_BACKFIRE)){
                return true;
            }
        }
        return false;
    }

    @Override
    protected void shootProjectile(LivingEntity shooter, Projectile projectile, int index, float speed, float divergence, float yaw, @Nullable LivingEntity target) {
        Vector3f vector3f;
        if (target != null) {
            double d = target.getX() - shooter.getX();
            double e = target.getZ() - shooter.getZ();
            double f = Math.sqrt(d * d + e * e);
            double g = target.getY(0.3333333333333333) - projectile.getY() + f * 0.2F;
            vector3f = calcVelocity(shooter, new Vec3(d, g, e), yaw);
        } else {
            Vec3 vec3d = shooter.getUpVector(1.0F);
            Quaternionf quaternionf = new Quaternionf().setAngleAxis(yaw * (float) (Math.PI / 180.0), vec3d.x, vec3d.y, vec3d.z);
            Vec3 vec3d2 = shooter.getViewVector(1.0F);
            vector3f = vec3d2.toVector3f().rotate(quaternionf);
        }

        projectile.shoot(vector3f.x(), vector3f.y(), vector3f.z(), speed, divergence);
        float h = getSoundPitch(shooter.getRandom(), index);
        shooter.level().playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(), SoundEvents.CROSSBOW_SHOOT, shooter.getSoundSource(), 1.0F, h);
    }

    public void beggarsShootAll(
            Level world,
            LivingEntity shooter,
            InteractionHand hand,
            ItemStack crossbow,
            float divergence,
            @Nullable LivingEntity target
    ){
        if (world instanceof ServerLevel serverWorld){

            ArrayList<ItemStack> projectilesList = new ArrayList<>(me.gv0id.arbalests.util.Compat.items(crossbow.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY)));
            for (ItemStack proj : projectilesList){

                Projectiles selected = getProjectileData(proj);
                float projectileSpeed = selected.getSpeed();
                this.shootRound(
                        serverWorld,
                        shooter,
                        hand,
                        crossbow,
                        proj,
                        projectileSpeed,
                        divergence,
                        shooter instanceof Player,
                        target
                );
            }
        }
        applyCooldown(crossbow, shooter, crossbow.getOrDefault(ModDataComponentTypes.ARBALEST_COOLDOWN, DEFAULT_COOLDOWN).seconds() * 2);

        crossbow.set(ModDataComponentTypes.DEADBEAT_CROSSBOW_CHARGING_COMPONENT_TYPE, DeadbeatCrossbowCharging.DEFAULT);
        crossbow.set(ModDataComponentTypes.CHARGE_VALUE, ChargeValueComponent.DEFAULT);
        crossbow.set(ModDataComponentTypes.DEADBEAT_CROSSBOW_CHARGING_COMPONENT_TYPE, DeadbeatCrossbowCharging.DEFAULT);

        crossbow.set(DataComponents.CHARGED_PROJECTILES, Compat.chargedProjectiles(List.of()));
    }


    public void shootAll(Level world,
                         LivingEntity shooter,
                         InteractionHand hand,
                         ItemStack stack,
                         float speed,
                         float divergence,
                         @Nullable LivingEntity target)
    {
        ChargedProjectiles temp = stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
        if (temp.isEmpty()) return;
        if (world instanceof ServerLevel serverWorld) {
            ChargeValueComponent chargeValueComponent = stack.getOrDefault(ModDataComponentTypes.CHARGE_VALUE, ChargeValueComponent.DEFAULT);

            ArrayList<ItemStack> tList = new ArrayList<>(me.gv0id.arbalests.util.Compat.items(temp));

            ItemStack projStack = tList.removeFirst();
            if (tList.isEmpty()){
                stack.set(DataComponents.CHARGED_PROJECTILES,ChargedProjectiles.EMPTY);
                stack.set(ModDataComponentTypes.CHARGE_VALUE, ChargeValueComponent.DEFAULT);
            }
            else
            {
                stack.set(DataComponents.CHARGED_PROJECTILES,Compat.chargedProjectiles(tList));
                stack.set(ModDataComponentTypes.CHARGE_VALUE, new ChargeValueComponent(
                        Math.max(chargeValueComponent.value() - 1, 0),
                        Math.max(chargeValueComponent.points() - getProjectileData(projStack).slots, 0)
                ));
            }

            if (projStack != null) {
                //shoot projectiles
                this.shootRound(
                        serverWorld,
                        shooter,
                        hand,
                        stack,
                        projStack, // Component stack of projectiles
                        speed,
                        divergence,
                        shooter instanceof Player,
                        target);
                if (shooter instanceof ServerPlayer serverPlayerEntity) {
                    // Triggers Criteria and Stat Increment
                    CriteriaTriggers.SHOT_CROSSBOW.trigger(serverPlayerEntity, stack);
                    serverPlayerEntity.awardStat(Stats.ITEM_USED.get(stack.getItem()));
                }
            }
        }
        else {
            ItemStack projStack = me.gv0id.arbalests.util.Compat.items(temp).getFirst();

            if (!projStack.isEmpty()) {
                Projectiles projectiles = getProjectileData(projStack);
                if (projectiles.hasClientShooting())
                    projectiles.clientShootingInterface.create(world,shooter,stack,projStack,target, speed, divergence);
            }
        }
    }

    protected void shootRound(
            ServerLevel world,
            LivingEntity shooter,
            InteractionHand hand,
            ItemStack stack,
            ItemStack projectileStack, // get the projectile stack
            float speed,
            float divergence,
            boolean critical,
            @Nullable LivingEntity target
    ){
        int s = 0;
        float f = EnchantmentHelper.processProjectileSpread(world, stack, shooter, 0.0F);
        s += (shooter.level() instanceof ServerLevel serverWorld ? EnchantmentHelper.processProjectileCount(serverWorld, stack, shooter, ROUND) : ROUND); // shoots amount based on enchantment
        if (stack.isEnchanted() ){
            ArrayList<Holder<Enchantment>> enchants = new ArrayList<>(stack.getEnchantments().keySet());
            for (Holder<Enchantment> echantment : enchants){
                if (echantment.is(Enchantments.MULTISHOT)){
                    s--;
                    f -= 5F;
                }
            }
        }

        ArrayList<ItemStack> projectiles = new ArrayList<>();
        projectiles.add(projectileStack);

        for (int i = 0; i < s - 1; i++){
            projectiles.add(projectileStack.copy());
        }

        float g = projectiles.size() == 1 ? 0.0F : 2.0F * f / (float)(projectiles.size() - 1);
        float h = (float)((projectiles.size() - 1) % 2) * g / 2.0F;
        float i = 1.0F;

        ItemEnchantments itemEnchantmentsComponent = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : itemEnchantmentsComponent.entrySet()){
            if (entry.getKey().is(ModEnchantments.FAST_BALL)){
                speed += 0.5F + (0.1F * entry.getIntValue());
            } else if (entry.getKey().is(ModEnchantments.SLOW_BALL)){
                speed *= Math.max(0.1F ,0.5F - (0.01F * entry.getIntValue()));
            }
        }

        for (int j = 0; j < s; j++) {
            ItemStack itemStack = projectiles.get(j);
            if (!itemStack.isEmpty()) {
                float k = h + i * (float)((j + 1) / 2) * g;
                i = -i;
                int l = j;

                Projectile projectileEntity;

                Projectiles proj = getProjectileData(itemStack);
                projectileEntity = proj.projectileBuilder.create(world,shooter,stack,itemStack,critical);
                float finalSpeed = speed;
                Compat.spawnProjectile(
                        projectileEntity,
                        world,
                        itemStack,
                        projectile -> this.shootProjectile(shooter, projectile, l, finalSpeed, divergence, k, target)
                );


                stack.hurtAndBreak(this.getDurabilityUse(itemStack), shooter, Compat.slot(hand));
                if (stack.isEmpty()) {
                    break;
                }
            }
        }
    }


    private static Vector3f calcVelocity(LivingEntity shooter, Vec3 direction, float yaw) {
        Vector3f vector3f = direction.toVector3f().normalize();
        Vector3f vector3f2 = new Vector3f(vector3f).cross(new Vector3f(0.0F, 1.0F, 0.0F));
        if ((double)vector3f2.lengthSquared() <= 1.0E-7) {
            Vec3 vec3d = shooter.getUpVector(1.0F);
            vector3f2 = new Vector3f(vector3f).cross(vec3d.toVector3f());
        }

        Vector3f vector3f3 = new Vector3f(vector3f).rotateAxis((float) (Math.PI / 2), vector3f2.x, vector3f2.y, vector3f2.z);
        return new Vector3f(vector3f).rotateAxis(yaw * (float) (Math.PI / 180.0), vector3f3.x, vector3f3.y, vector3f3.z);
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
        ChargedProjectiles chargedProjectilesComponent = stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
        if (!isFullyCharged(stack) && isNotLoaded(stack)){

            List<ItemStack> list = me.gv0id.arbalests.util.Compat.items(chargedProjectilesComponent);
            int slots = getAmmo(stack);
            for (ItemStack stack1 : list){
                slots -= getProjectileData(stack1).slots;
            }
            if (slots > 0){
                tooltip.add(Component.translatable("item.arbalests.deadbeat_crossbow.right_click_request").withStyle(ChatFormatting.GRAY));

                if (!me.gv0id.arbalests.util.Compat.items(chargedProjectilesComponent).isEmpty())
                    tooltip.add(CommonComponents.SPACE);
            }

        }

        if (!chargedProjectilesComponent.isEmpty()) {
            List<ItemStack> itemList = me.gv0id.arbalests.util.Compat.items(chargedProjectilesComponent);
            tooltip.add(Component.translatable("item.arbalests.deadbeat_crossbow.projectile").withStyle(ChatFormatting.DARK_PURPLE));

            for (ItemStack itemStack : itemList){
                tooltip.add((itemStack.getDisplayName().copy().withStyle(ChatFormatting.BLUE)));
                if (type.isAdvanced() && itemStack.is(Items.FIREWORK_ROCKET)) {
                    List<Component> list = Lists.newArrayList();
                    Compat.addStackDetails(itemStack, context, list, type);
                    if (!list.isEmpty()) {
                        list.replaceAll(text -> Component.literal("  ").append(text).withStyle(ChatFormatting.GRAY));
                        tooltip.addAll(list);
                    }
                }
            }
        }
    }


    // - - - - - - PROJECTILES - - - - - - //
    // Arrow
    protected static Projectile createArrow(Level world, LivingEntity shooter, ItemStack weaponStack, ItemStack projectileStack, boolean critical){
        ArrowItem arrowItem2 = projectileStack.getItem() instanceof ArrowItem arrowItem ? arrowItem : (ArrowItem)Items.ARROW;
        AbstractArrow persistentProjectileEntity = arrowItem2.createArrow(world, projectileStack, shooter, weaponStack);
        if (critical) {
            persistentProjectileEntity.setCritArrow(true);
        }
        persistentProjectileEntity.setSoundEvent(SoundEvents.CROSSBOW_HIT);

        return persistentProjectileEntity;
    }
    // Disc
    public static MusicDiscEntity spawnDisc(Level world, LivingEntity shooter, ItemStack stack, ItemStack projectileStack, boolean critical){

        MusicDiscEntity disc = new MusicDiscEntity(world,shooter,projectileStack,4,false,true);
        // Shot from the crossbow: spinning much faster than a throw, with a sonic boom as it leaves
        disc.setSpinAmount(MusicDiscEntity.CROSSBOW_SPIN);
        disc.launchBoom();
        // and it gets unstable three times as fast
        disc.markCrossbowShot();
        // (a Cosmic Disc comes back even from a crossbow)
        if (me.gv0id.arbalests.entity.projectile.CosmicDiscs.is(projectileStack)) disc.comeBack();
        return disc;
    }
    // Sonic Boom
    public static Projectile spawnSonicBoom(Level world, LivingEntity shooter, ItemStack weaponStack, ItemStack projectileStack, boolean critical){

        shooter.addEffect(new MobEffectInstance(ModEffects.STRAFE,1,0,true,true,false));

        return new SonicBoomProjectile(world, shooter, 5F, true, getProjectileData(projectileStack).speed, shooter.getLookAngle());
    }
    public static void clientShootSonicBoom(LivingEntity shooter){
        Vec3 vec3d = shooter.getViewVector(1.0F).normalize();
        Vec3 vel = shooter.getDeltaMovement();
        vel = new Vec3(vel.x,vel.y < 0 && vec3d.y < 0? 0: vel.y , vel.z);

        float strength = 1;

        shooter.setDeltaMovement((-vec3d.x * strength) + vel.x, (-vec3d.y * strength) + vel.y, (-vec3d.z * strength) + vel.z);
        //shooter.addStatusEffect(new StatusEffectInstance(ModEffects.STRAFE,5,0,true,true,true));
    }
    // EXPERIMENTAL FEATURE
    // Nether Star
    public static void netherStarTick(Level world, LivingEntity shooter, ItemStack weaponStack, int slot){
        if (shooter instanceof Player){

            ArrayList<Entity> entityList = new ArrayList<>();
            ArrayList<Float> angleList = new ArrayList<>();

            // List all entities in Range
            for (Entity entity : world.getEntities(shooter, shooter.getBoundingBox().inflate(50F), entity -> entity instanceof LivingEntity)){
                Vec3 angle = entity.position().add(entity.getEyePosition()).scale(0.5).subtract(shooter.getEyePosition()).normalize().subtract(shooter.getViewVector(1F));
                float ang = (float) angle.length();
                if (ang < 0.2F){
                    if (shooter.hasLineOfSight(entity)){
                        entityList.add(entity);
                        angleList.add(ang);
                    }
                }
            }
            // Filter List
            /*
            if (!entityList.isEmpty()){
                float minDist = (float) entityList.getFirst().squaredDistanceTo(shooter);
                Entity target = entityList.getFirst();
                float tempDist;
                int i = 0;
                for (Entity entity : entityList){
                    if (i == 0){
                        i++;
                        continue;
                    }
                    tempDist = (float) entity.squaredDistanceTo(shooter);
                    if (tempDist < minDist){
                        target = entity;
                        minDist = tempDist;
                    }
                }
                ((EntityInterface) target).arbalests$setTag(true);
            }

             */

            // Second Filter Type
            if (!entityList.isEmpty()){
                float minAngle = angleList.getFirst();
                Entity target = entityList.getFirst();
                float tempDist;
                for (int i = 1; i < angleList.size(); i++){
                    tempDist = angleList.get(i);
                    if (tempDist < minAngle){
                        target = entityList.get(i);
                        minAngle = tempDist;
                    }
                }
                ((EntityInterface) target).arbalests$setTag(true);
            }
        }
    }

    public static Projectile spawnWindCharge(Level world, LivingEntity shooter, ItemStack weaponStack, ItemStack projectileStack, boolean critical){
        float knockback = 1.3F;

        ItemEnchantments itemEnchantmentsComponent = weaponStack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : itemEnchantmentsComponent.entrySet()){
            if ((entry.getKey().is(Enchantments.MULTISHOT) || entry.getKey().is(ModEnchantments.BEGGARS_BACKFIRE)) && entry.getIntValue() > 1){
                knockback -= 0.5F + Math.min((entry.getIntValue() - 1) * 0.05F, 0.7F);
            }
        }

        return new WindGaleEntity(shooter,world,shooter.getX(),shooter.getEyeY() - 0.15F,shooter.getZ(),shooter.getDeltaMovement(),knockback,3F);
    }


    // Get Data
    public static Projectiles getProjectileData(ItemStack stack){
        if (stack.is(ModItemTypeTags.DEADBEAT_PROJECTILE)){
            for (Projectiles projectile : Projectiles.values()){
                if (stack.is(projectile.getItem())){
                    return projectile;
                }
            }
        }
        return Projectiles.NONE;
    }


    public enum Projectiles implements StringRepresentable {
        NONE(null,1.0F,3.0F, 1, 3,DeadbeatCrossbowItem::createArrow),
        ARROW(Items.ARROW, 0.9F, 2.0F,1, 3,DeadbeatCrossbowItem::createArrow),
        TIPPED_ARROW(Items.TIPPED_ARROW, 1.0F, 2.0F,1,5, DeadbeatCrossbowItem::createArrow, "POTION", "head", "base"),
        SPECTRAL_ARROW(Items.SPECTRAL_ARROW,1.0F, 3.2F,1,3, DeadbeatCrossbowItem::createArrow),
        ROCKET(Items.FIREWORK_ROCKET,0.8F,1.6F,1,2,
                (world,shooter,weaponStack, projectileStack, critical) -> new FireworkRocketEntity(
                        world, projectileStack, shooter, shooter.getX(), shooter.getEyeY() - 0.15F, shooter.getZ(), true
                )
        ),
        WIND_CHARGE(Items.WIND_CHARGE, 0.2F, 2.5F,1,1, DeadbeatCrossbowItem::spawnWindCharge
        ),
        SNOWBALL(Items.SNOWBALL, 0.0F, 5.0F,1,1,
                (world,shooter,weaponStack, projectileStack, critical) -> new SnowProjectileEntity(
                        world, shooter, projectileStack
                )
        ),
        EGG(Items.EGG,0.0F, 6.0F,1,0,
                (world,shooter,weaponStack, projectileStack, critical) -> new CustomEggProjectileEntity(
                        world,shooter,projectileStack
                )
        ),
        ENDER_PEARL(Items.ENDER_PEARL, 2.0F, 5.0F,1,3,
                (world,shooter,weaponStack, projectileStack, critical) -> new CustomEnderPearlEntity(
                        world, shooter, projectileStack
                )
        ),
        FIREBALL(Items.FIRE_CHARGE, 1.0F, 3.2F,1,2,
                (world,shooter,weaponStack, projectileStack, critical) -> new CustomFireBallEntity(
                        shooter,world,shooter.getX() ,shooter.getEyeY() - 0.15F, shooter.getZ(),shooter.getDeltaMovement(),2.8F,2F
                )
        ),
        COPPER_DISC(ModItems.COPPER_DISC, 0.5F, 4.0F, 1,2,
                DeadbeatCrossbowItem::spawnDisc,
                "MUSIC"),
        CRYSTAL(Items.END_CRYSTAL, 4F,1.0F, 3,5,
                (world,shooter,weaponStack, projectileStack, critical) ->
                new EndCrystalProjectileEntity(world, shooter)),
        ECHO_CRYSTAL(ModItems.ECHO_CRYSTAL, 5F, 10.0F, 3,10,
                DeadbeatCrossbowItem::spawnSonicBoom,
                ((world, shooter, weapon, projectile, target, speed, divergence) -> DeadbeatCrossbowItem.clientShootSonicBoom(shooter) )),

        NETHER_STAR(Items.NETHER_STAR, 1F,1F,3,10,DeadbeatCrossbowItem::createArrow, DeadbeatCrossbowItem::netherStarTick);


        public static final EnumCodec<Projectiles> CODEC = StringRepresentable.fromEnum(Projectiles::values);
        final Item item;
        final TagKey<Item> tagKey = null;
        String enumName;

        final float cooldown;
        final float speed;
        final int slots;
        final int crossbowDamage;

        final ProjectileInterface projectileBuilder;
        ClientShootingInterface clientShootingInterface;
        TickInterface tickInterface;

        boolean tinted = false;
        boolean clientShooting = false;
        boolean variation = false;
        boolean tick = false;

        String[] layers = null;

        // - - - - - Constructor - - - - - //
        Projectiles(Item item, float cooldown, float speed, int slots, int crossbowDamage, ProjectileInterface projectileBuilder){
            this.item = item;
            this.cooldown = cooldown;
            this.speed = speed;
            this.slots = slots;
            this.crossbowDamage = crossbowDamage;

            this.projectileBuilder = projectileBuilder;
        }

        Projectiles(Item item, float cooldown, float speed, int slots, int crossbowDamage, ProjectileInterface projectileBuilder, ClientShootingInterface clientShootingInterface){
            this.item = item;
            this.cooldown = cooldown;
            this.speed = speed;
            this.slots = slots;
            this.crossbowDamage = crossbowDamage;

            this.projectileBuilder = projectileBuilder;

            this.clientShootingInterface = clientShootingInterface;
            this.clientShooting = true;
        }
        Projectiles(Item item, float cooldown, float speed, int slots, int crossbowDamage, ProjectileInterface projectileBuilder, TickInterface tickInterface){
            this.item = item;
            this.cooldown = cooldown;
            this.speed = speed;
            this.slots = slots;
            this.crossbowDamage = crossbowDamage;

            this.projectileBuilder = projectileBuilder;

            this.tickInterface = tickInterface;
            this.tick = true;
        }

        Projectiles(Item item, float cooldown, float speed, int slots, int crossbowDamage, ProjectileInterface projectileBuilder, ClientShootingInterface clientShootingInterface, TickInterface tickInterface){
            this.item = item;
            this.cooldown = cooldown;
            this.speed = speed;
            this.slots = slots;
            this.crossbowDamage = crossbowDamage;

            this.projectileBuilder = projectileBuilder;

            this.clientShootingInterface = clientShootingInterface;
            this.clientShooting = true;

            this.tickInterface = tickInterface;
            this.tick = true;
        }

        Projectiles(Item item, float cooldown, float speed, int slots, int crossbowDamage, ProjectileInterface projectileBuilder, String tintSourceEnumName, String... layerSuffix){
            this.item = item;
            this.cooldown = cooldown;
            this.speed = speed;
            this.slots = slots;
            this.crossbowDamage = crossbowDamage;

            this.projectileBuilder = projectileBuilder;

            this.enumName = tintSourceEnumName;
            this.tinted = true;
            this.layers = layerSuffix;
        }

        Projectiles(Item item, float cooldown, float speed, int slots, int crossbowDamage,ProjectileInterface projectileBuilder, String variationEnumName){
            this.item = item;
            this.cooldown = cooldown;
            this.speed = speed;
            this.slots = slots;
            this.crossbowDamage = crossbowDamage;

            this.projectileBuilder = projectileBuilder;

            this.enumName = variationEnumName;
            this.variation = true;
        }
        // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - //

        // - - - - - Getters - - - - - //
        public float getSpeed() {
            return speed;
        }
        public float getCooldown() {
            return cooldown;
        }
        public Item getItem() {return item;}
        public int getCrossbowDamage(){return this.crossbowDamage;}
        public String getName() {
            if (this.item == null)
                return "none";
            return (item.toString().split(":"))[1];
        }
        public String getEnumName(){return enumName;}
        public String[] getLayers(){return layers;}
        public TagKey<Item> getTagKey() {return tagKey;}
        // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - //

        // - - - - - Booleans - - - - - //
        public boolean isTinted(){return tinted;}
        public boolean isVariation(){return variation;}
        public boolean hasClientShooting(){return clientShooting;}
        public boolean doTick() {return this.tick;}
        // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - //


        // - - - - - Stringfy - - - - - //
        @Override
        public String getSerializedName() {
            if (this.item == null) {
                return "none";
            }
            return (item.toString().split(":"))[1];
        }
        // - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - //


    }

    @FunctionalInterface
    interface ProjectileInterface {
        Projectile create(Level world, LivingEntity shooter, ItemStack weaponStack, ItemStack projectileStack, boolean critical);
    }

    @FunctionalInterface
    interface ClientShootingInterface {
        void create(Level world, LivingEntity shooter, ItemStack weapon, ItemStack projectile, Entity target, float speed, float divergence);
    }

    @FunctionalInterface
    interface TickInterface {
        void tick(Level world, LivingEntity shooter, ItemStack stack, int slot);
    }


    public static final Predicate<ItemStack> DEADBEAT_CROSSBOW_HELD_PROJECTILES = stack -> stack.is(ModItemTypeTags.DEADBEAT_PROJECTILE);

    public record LoadingSounds(Optional<Holder<SoundEvent>> start, Optional<Holder<SoundEvent>> mid, Optional<Holder<SoundEvent>> end) {
        public static final Codec<CrossbowItem.ChargingSounds> CODEC = RecordCodecBuilder.create(
                instance -> instance.group(
                                SoundEvent.CODEC.optionalFieldOf("start").forGetter(CrossbowItem.ChargingSounds::start),
                                SoundEvent.CODEC.optionalFieldOf("mid").forGetter(CrossbowItem.ChargingSounds::mid),
                                SoundEvent.CODEC.optionalFieldOf("end").forGetter(CrossbowItem.ChargingSounds::end)
                        )
                        .apply(instance, CrossbowItem.ChargingSounds::new)
        );
    }
}
