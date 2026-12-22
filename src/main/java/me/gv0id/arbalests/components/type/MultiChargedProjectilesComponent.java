package me.gv0id.arbalests.components.type;

import com.google.common.collect.Lists;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class MultiChargedProjectilesComponent {
    public static final MultiChargedProjectilesComponent DEFAULT = new MultiChargedProjectilesComponent(List.of());

    // Codec (WTF IS A CODEC)
    public static final Codec<MultiChargedProjectilesComponent> CODEC = ItemStack.CODEC
            .listOf()
            .xmap(MultiChargedProjectilesComponent::new, MultiChargedProjectilesComponent::RetList);


    // Packet Codec (WTF IS A PACKET CODEC)
    public static final StreamCodec<RegistryFriendlyByteBuf, MultiChargedProjectilesComponent> PACKET_CODEC = ItemStack.STREAM_CODEC
            .apply(ByteBufCodecs.list())
            .map(MultiChargedProjectilesComponent::new, MultiChargedProjectilesComponent::RetList);

    private final List<List<ItemStack>> projectileChamber;

    private final List<ItemStack> projectiles;

    private List<ItemStack> RetList(){
        List<ItemStack> temp = this.projectileChamber.getFirst();

        int i = 0;
        for (List<ItemStack> l : this.projectileChamber){
            if (i > 0){
                temp.addAll(l);
            }
            i++;
        }

        return temp;
    }

    public static MultiChargedProjectilesComponent removeAmount(int amount, MultiChargedProjectilesComponent stack){
        MultiChargedProjectilesComponent temp = stack;
        for (int i = 0; (i < amount) && (i < temp.projectiles.size()); i++) {
            temp.projectiles.remove(i);
        }

        return  temp;
    }

    private MultiChargedProjectilesComponent(List<ItemStack> projectiles) {
        this.projectiles = projectiles;
        this.projectileChamber = List.of(projectiles);
    }

    public static MultiChargedProjectilesComponent of(ItemStack projectile) {
        return new MultiChargedProjectilesComponent(List.of(projectile.copy()));
    }

    public static MultiChargedProjectilesComponent ofList(List<ItemStack> projectiles) {
        return new MultiChargedProjectilesComponent(List.copyOf(Lists.<ItemStack, ItemStack>transform(projectiles, ItemStack::copy)));
    }

    public boolean contains(Item item) {
        for (ItemStack itemStack : this.projectiles) {
            if (itemStack.is(item)) {
                return true;
            }
        }

        return false;
    }

    public List<ItemStack> getProjectiles() {
        return this.projectiles;
    }

    public boolean isEmpty() {
        return this.projectiles.isEmpty();
    }

    public boolean equals(Object o) {

        if (this == o) {
            return true;
        } else {
            return o instanceof MultiChargedProjectilesComponent multiChargedProjectilesComponent && ItemStack.listMatches(this.projectiles, multiChargedProjectilesComponent.projectiles);
        }
    }

    public int hashCode() {
        return ItemStack.hashStackList(this.projectiles);
    }

    public String toString() {
        return "MultiChargedProjectiles[items=" + this.projectiles + "]";
    }
}
