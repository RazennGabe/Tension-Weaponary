package me.gv0id.arbalests.item;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/// Which music disc a copper disc carries; drives the item model select properties.
public enum ItemVariation implements StringRepresentable {
    NONE(null),
    D13(Items.MUSIC_DISC_13),
    D11(Items.MUSIC_DISC_11),
    D_BLOCKS(Items.MUSIC_DISC_BLOCKS),
    D_CAT(Items.MUSIC_DISC_CAT),
    D_5(Items.MUSIC_DISC_5),
    D_CHIRP(Items.MUSIC_DISC_CHIRP),
    D_CREATOR(Items.MUSIC_DISC_CREATOR),
    D_CREATOR_MUSIC_BOX(Items.MUSIC_DISC_CREATOR_MUSIC_BOX),
    D_FAR(Items.MUSIC_DISC_FAR),
    D_MALL(Items.MUSIC_DISC_MALL),
    D_MELLOHI(Items.MUSIC_DISC_MELLOHI),
    D_OTHERSIDE(Items.MUSIC_DISC_OTHERSIDE),
    D_PIGSTEP(Items.MUSIC_DISC_PIGSTEP),
    D_PRECIPICE(Items.MUSIC_DISC_PRECIPICE),
    D_RELIC(Items.MUSIC_DISC_RELIC),
    D_STAL(Items.MUSIC_DISC_STAL),
    D_STRAD(Items.MUSIC_DISC_STRAD),
    D_WAIT(Items.MUSIC_DISC_WAIT),
    D_WARD(Items.MUSIC_DISC_WARD);


    public static final StringRepresentable.EnumCodec<ItemVariation> CODEC = StringRepresentable.fromEnum(ItemVariation::values);
    public final Item item;

    ItemVariation(Item item){
        this.item = item;
    }

    @Override
    public String getSerializedName(){
        if (this.item == null)
            return "none";
        return (item.toString().split(":"))[1];
    }

    public static ItemVariation getItemVariation(ItemStack stack){
        for(ItemVariation itemVariation : ItemVariation.values()){
            if (stack.is(itemVariation.item)) return itemVariation;
        }
        return ItemVariation.NONE;
    }
}
