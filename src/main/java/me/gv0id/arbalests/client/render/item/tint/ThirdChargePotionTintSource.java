package me.gv0id.arbalests.client.render.item.tint;

//? if >=1.21.4 {
import net.minecraft.client.color.item.ItemTintSource;
//?}
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.ARGB;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Objects;

//? if >=1.21.4 {
public record ThirdChargePotionTintSource(int defaultColor) implements ItemTintSource {
//?} else {
/*public record ThirdChargePotionTintSource(int defaultColor) {
*///?}
    public static final MapCodec<ThirdChargePotionTintSource> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(ExtraCodecs.RGB_COLOR_CODEC.fieldOf("default").forGetter(ThirdChargePotionTintSource::defaultColor)).apply(instance, ThirdChargePotionTintSource::new)
    );

    public ThirdChargePotionTintSource() {
        this(-13083194);
    }

    public int calculate(ItemStack stack, @Nullable ClientLevel world, @Nullable LivingEntity user) {
        ArrayList<ItemStack> stk = new ArrayList<>(me.gv0id.arbalests.util.Compat.items(Objects.requireNonNull(stack.get(DataComponents.CHARGED_PROJECTILES))));
        if(stk.size() < 3){
            return ARGB.opaque(this.defaultColor);
        }

        PotionContents potionContentsComponent = (PotionContents)stk.get(2).get(DataComponents.POTION_CONTENTS);
        if (potionContentsComponent == null) {
            return ARGB.opaque(this.defaultColor);
        }
        //? if >=1.21.4 {
        return ARGB.opaque(potionContentsComponent.getColorOr(this.defaultColor));
        //?} else {
        /*return ARGB.opaque(potionContentsComponent.getColor());
        *///?}
    }

    //? if >=1.21.4 {
    @Override
    public MapCodec<ThirdChargePotionTintSource> type() {
        return CODEC;
    }
    //?}
}