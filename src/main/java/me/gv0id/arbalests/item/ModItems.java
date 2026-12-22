package me.gv0id.arbalests.item;

import me.gv0id.arbalests.util.Compat;

import net.minecraft.world.item.CreativeModeTab;
//? if <26.3 {
import net.minecraft.world.item.alchemy.PotionBrewing;
//?}

import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.components.ModDataComponentTypes;
import me.gv0id.arbalests.components.type.ArbalestCooldown;
import me.gv0id.arbalests.components.type.ChargeValueComponent;
import me.gv0id.arbalests.components.type.DeadbeatCrossbowCharging;
import me.gv0id.arbalests.item.custom.CopperDiscItem;
import me.gv0id.arbalests.item.custom.DeadbeatCrossbowItem;
import me.gv0id.arbalests.item.potion.ModPotions;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class ModItems {

    public static final Item CURSED_COPPER_NUGGET = register(
            "cursed_copper_nugget",
            Item::new,
            new Item.Properties().rarity(Rarity.UNCOMMON)
    );

    public static final Item ECHO_CRYSTAL = register(
            "echo_crystal",
            Item::new,
            new Item.Properties()
                    .rarity(Rarity.RARE)
                    .stacksTo(16)
    );

    //Tension Repeater
    public static final Item DEADBEAT_CROSSBOW = register(
            "deadbeat_crossbow",
            DeadbeatCrossbowItem::new,
            new Item.Properties()
                    .stacksTo(1)
                    .durability(465)
                    .component(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY)
                    .component(ModDataComponentTypes.ARBALEST_COOLDOWN, new ArbalestCooldown(0.5f))
                    .component(ModDataComponentTypes.CHARGE_VALUE, ChargeValueComponent.DEFAULT)
                    //? if >=1.21.2 {
                    .enchantable(1)
                    .useCooldown(1)
                    //?}
                    .component(ModDataComponentTypes.DEADBEAT_CROSSBOW_CHARGING_COMPONENT_TYPE, DeadbeatCrossbowCharging.DEFAULT)
    );

    public static final Item COPPER_DISC = register(
            "copper_disc",
            CopperDiscItem::new,
            new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.UNCOMMON)
                    .durability(300)
                    //.useCooldown(0.5F)
                    .component(DataComponents.CHARGED_PROJECTILES,ChargedProjectiles.EMPTY)
                    .attributes(ItemAttributeModifiers.builder()
                            .add(
                                    Attributes.ATTACK_DAMAGE,
                                    new AttributeModifier(
                                            Item.BASE_ATTACK_DAMAGE_ID, 3, AttributeModifier.Operation.ADD_VALUE
                                    ),
                                    EquipmentSlotGroup.MAINHAND
                            )
                            .add(
                                    Attributes.ATTACK_SPEED,
                                    new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -1.5, AttributeModifier.Operation.ADD_VALUE),
                                    EquipmentSlotGroup.MAINHAND
                            )
                            .build())

    );

    // ----------------------------------------------------------------------------------------------------------

    public static ArrayList<Item> discList = new ArrayList<>(
            List.of(
                    Items.MUSIC_DISC_13,
                    Items.MUSIC_DISC_11,
                    Items.MUSIC_DISC_BLOCKS,
                    Items.MUSIC_DISC_CAT,
                    Items.MUSIC_DISC_5,
                    Items.MUSIC_DISC_CHIRP,
                    Items.MUSIC_DISC_CREATOR,
                    Items.MUSIC_DISC_CREATOR_MUSIC_BOX,
                    Items.MUSIC_DISC_FAR,
                    Items.MUSIC_DISC_MALL,
                    Items.MUSIC_DISC_MELLOHI,
                    Items.MUSIC_DISC_OTHERSIDE,
                    Items.MUSIC_DISC_PIGSTEP,
                    Items.MUSIC_DISC_PRECIPICE,
                    Items.MUSIC_DISC_RELIC,
                    Items.MUSIC_DISC_STAL,
                    Items.MUSIC_DISC_STRAD,
                    Items.MUSIC_DISC_WAIT,
                    Items.MUSIC_DISC_WARD
            )
    );

    public static void initialize() {
    }

    /// Loader independent view of a creative tab being filled.
    public interface CreativeTabOutput {
        void addAfter(ItemStack anchor, ItemStack stack);
        void add(ItemStack stack);
    }

    /// Adds this mod's items to vanilla creative tabs. Called from each loader's tab event.
    public static void fillCreativeTab(ResourceKey<CreativeModeTab> tab, CreativeTabOutput output) {
        if (tab.equals(CreativeModeTabs.INGREDIENTS)) {
            output.addAfter(new ItemStack(Items.OMINOUS_TRIAL_KEY), new ItemStack(ModItems.CURSED_COPPER_NUGGET));
        }
        else if (tab.equals(CreativeModeTabs.COMBAT)) {
            output.addAfter(new ItemStack(Items.CROSSBOW), new ItemStack(ModItems.DEADBEAT_CROSSBOW));
            output.addAfter(new ItemStack(Items.END_CRYSTAL), new ItemStack(ModItems.ECHO_CRYSTAL));
            output.add(new ItemStack(ModItems.COPPER_DISC));
            for (Item item : discList){
                ItemStack temp = ModItems.COPPER_DISC.getDefaultInstance();
                temp.set(DataComponents.CHARGED_PROJECTILES, Compat.chargedProjectiles(item.getDefaultInstance()));
                output.add(temp);
            }
        }
    }

    //? if <26.3 {
    /// Brewing recipes; both loaders hand out the vanilla builder. From 26.3 brewing is data driven: see ModRecipesProvider.
    public static void registerBrewing(PotionBrewing.Builder builder) {
        builder.addMix(Potions.WIND_CHARGED, Items.FERMENTED_SPIDER_EYE, ModPotions.UNSTABLE_STRAFE_POTION);
        builder.addMix(ModPotions.UNSTABLE_STRAFE_POTION, Items.OMINOUS_BOTTLE, ModPotions.STRAFE_POTION);
    }
    //?}

    // ----------------------------------------------------------------------------------------------------------
    // registry functions
    private static Item register(
            String id,
            Function<Item.Properties, Item> factory,
            Item.Properties settings)
    {
        ResourceLocation itemID = ResourceLocation.fromNamespaceAndPath(Arbalests.MOD_ID, id);


        return register(ResourceKey.create(Registries.ITEM, itemID), factory, settings);
    }

    private static Item register(ResourceKey<Item> key, Function<Item.Properties, Item> factory, Item.Properties settings) {
        //? if >=1.21.2 {
        Item item = factory.apply(settings.setId(key));
        //?} else {
        /*Item item = factory.apply(settings);
        *///?}
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }

}