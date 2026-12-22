package me.gv0id.arbalests.datagen.models;
//? if >=1.21.4 {

// Item models are generated with the 1.21.4 node and shared by 1.21.1 (see build.fabric.gradle.kts).
//? if fabric {

import me.gv0id.arbalests.item.ItemVariation;
import static me.gv0id.arbalests.item.ItemVariation.getItemVariation;
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.client.property.bool.CopperDiscChargedProperty;
import me.gv0id.arbalests.client.property.bool.DeadbeatCrossbowChargingProperty;
import me.gv0id.arbalests.client.property.numeric.DeadbeatCrossbowPullProperty;
import me.gv0id.arbalests.client.property.select.*;
import me.gv0id.arbalests.client.render.item.tint.MainChargePotionTintSource;
import me.gv0id.arbalests.client.render.item.tint.SecondChargePotionTintSource;
import me.gv0id.arbalests.client.render.item.tint.ThirdChargePotionTintSource;
import me.gv0id.arbalests.item.ModItems;
import me.gv0id.arbalests.item.custom.CopperDiscItem;
import me.gv0id.arbalests.item.custom.DeadbeatCrossbowItem;
import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.SelectItemModel;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.ArrayList;
import java.util.Optional;

public class ModModelProvider extends FabricModelProvider {

    public ModModelProvider(FabricDataOutput output) {
        super(output);
    }

    @Override
    public void generateBlockStateModels(BlockModelGenerators blockStateModelGenerator) {
    }


    @Override
    public void generateItemModels(ItemModelGenerators itemModelGenerator) {
        this.registerDeadbeatCrossbow2(ModItems.DEADBEAT_CROSSBOW,itemModelGenerator);
        this.registerCopperDisc(ModItems.COPPER_DISC,itemModelGenerator);
    }

    public final void registerCopperDisc(Item item, ItemModelGenerators itemModelGenerator){
        ItemModel.Unbaked unbaked = ItemModelUtils.plainModel(ModelLocationUtils.getModelLocation(item));

        ArrayList<SelectItemModel.SwitchCase<CopperDiscItem.Music>> varList = new ArrayList<>();

        CopperDiscItem.Music[] projArray = CopperDiscItem.Music.values();

        for (CopperDiscItem.Music music : projArray){
                varList.add(
                        ItemModelUtils.when(music, ItemModelUtils
                                .plainModel(itemModelGenerator.createFlatItemModel(item,"_" + music.getSerializedName(), ModModels.COPPER_DISC)))
                );
        }

        // A cosmic disc in flight draws as the cosmic disc (with its baked texture where the shader can't draw it)
        // (a Revengeful Disc is dark, over everything else)
        itemModelGenerator.itemModelOutput.accept(item, ItemModelUtils.conditional(
                new me.gv0id.arbalests.client.property.bool.CopperDiscRevengefulProperty(),
                ItemModelUtils.plainModel(me.gv0id.arbalests.Arbalests.identifierOf("item/revengeful_disc")),
                ItemModelUtils.conditional(
                        new me.gv0id.arbalests.client.property.bool.CopperDiscCosmicProperty(),
                        ItemModelUtils.conditional(
                                new me.gv0id.arbalests.client.property.bool.CosmicBakedProperty(),
                                ItemModelUtils.plainModel(me.gv0id.arbalests.Arbalests.identifierOf("item/cosmic_disc_baked")),
                                ItemModelUtils.plainModel(me.gv0id.arbalests.Arbalests.identifierOf("item/cosmic_disc"))
                        ),
                        ItemModelUtils.conditional(
                                new CopperDiscChargedProperty(),
                                ItemModelUtils.select(
                                        new CopperDiscVariationTypeProperty(),
                                        unbaked,
                                        varList
                                ),
                                unbaked
                        )
                ))

        );
    }

    public final void registerDeadbeatCrossbow2(Item item, ItemModelGenerators itemModelGenerator){
        ItemModel.Unbaked unbaked = ItemModelUtils.plainModel(ModelLocationUtils.getModelLocation(item));
        ItemModel.Unbaked unbaked2 = ItemModelUtils.plainModel(itemModelGenerator.createFlatItemModel(item, "_pulling_0", ModModels.DEADBEAT_CROSSBOW));
        ItemModel.Unbaked unbaked3 = ItemModelUtils.plainModel(itemModelGenerator.createFlatItemModel(item, "_pulling_1", ModModels.DEADBEAT_CROSSBOW));
        ItemModel.Unbaked unbaked4 = ItemModelUtils.plainModel(itemModelGenerator.createFlatItemModel(item, "_pulling_2", ModModels.DEADBEAT_CROSSBOW));
        ItemModel.Unbaked unbaked5 = ItemModelUtils.plainModel(itemModelGenerator.createFlatItemModel(item, "_pulling_3", ModModels.DEADBEAT_CROSSBOW));

        ArrayList<SelectItemModel.SwitchCase<DeadbeatCrossbowItem.Projectiles>> mainChargeList = new ArrayList<>();
        ArrayList<SelectItemModel.SwitchCase<DeadbeatCrossbowItem.Projectiles>> secondChargeList = new ArrayList<>();
        ArrayList<SelectItemModel.SwitchCase<DeadbeatCrossbowItem.Projectiles>> thirdChargeList = new ArrayList<>();

        DeadbeatCrossbowItem.Projectiles[] projArray = DeadbeatCrossbowItem.Projectiles.values();

        int i = 0;
        for (DeadbeatCrossbowItem.Projectiles projectile : projArray){
            if (i > 0 && !projectile.isTinted() && !projectile.isVariation()) {
                Arbalests.LOGGER.info("<> Generated charge name: _{}", projectile.getName());

                mainChargeList.add(ItemModelUtils.when(projectile, ItemModelUtils.plainModel(itemModelGenerator
                                                .createFlatItemModel(item, "_" + projectile.getName(), ModModels.DEADBEAT_CROSSBOW_MAIN_CHARGE)
                                        )
                                )
                );

                secondChargeList.add(ItemModelUtils.when(projectile, ItemModelUtils.plainModel(itemModelGenerator
                                                .createFlatItemModel(item, "_second_" + projectile.getName(), ModModels.DEADBEAT_CROSSBOW_CHARGE)
                                        )
                                )
                );
                thirdChargeList.add(ItemModelUtils.when(projectile, ItemModelUtils.plainModel(itemModelGenerator
                                                .createFlatItemModel(item, "_third_" + projectile.getName(), ModModels.DEADBEAT_CROSSBOW_CHARGE)
                                        )
                                )
                );
            }
            else if (projectile.isTinted()){
                Arbalests.LOGGER.info("<Tinted> Generated charge name: _{}", projectile.getName());

                mainChargeList.add(unbaked_tinted_builder(item, "_", "deadbeat_main_charge", projectile ,itemModelGenerator, tintSourceEnum.valueOf(projectile.getEnumName()).mainTintSource ));
                secondChargeList.add(unbaked_tinted_builder(item, "_second_", "deadbeat_charge", projectile ,itemModelGenerator, tintSourceEnum.valueOf(projectile.getEnumName()).secondTintSource));
                thirdChargeList.add(unbaked_tinted_builder(item, "_third_", "deadbeat_charge", projectile ,itemModelGenerator, tintSourceEnum.valueOf(projectile.getEnumName()).thirdTintSource));

            }
            else if (projectile.isVariation()){
                Arbalests.LOGGER.info("<Var> Generated charge name: _{}", projectile.getName());

                VarSourceEnum temp = VarSourceEnum.valueOf(projectile.getEnumName());

                mainChargeList.add(unbaked_variation_builder(item, "_", ModModels.DEADBEAT_CROSSBOW_MAIN_CHARGE, projectile, itemModelGenerator, temp, temp.variationSelectProperty));
                secondChargeList.add(unbaked_variation_builder(item, "_second_", ModModels.DEADBEAT_CROSSBOW_MAIN_CHARGE, projectile, itemModelGenerator, temp, temp.variationSelectProperty2));
                thirdChargeList.add(unbaked_variation_builder(item, "_third_", ModModels.DEADBEAT_CROSSBOW_MAIN_CHARGE, projectile, itemModelGenerator, temp, temp.variationSelectProperty3));
            }
            i++;
        }
        // - - -

        Arbalests.LOGGER.info("Creating output...");

        itemModelGenerator.itemModelOutput.accept(item,
                ItemModelUtils.composite(
                        ItemModelUtils.select(
                                new DeadbeatCrossbowChargeTypeProperty(),
                                ItemModelUtils.plainModel(itemModelGenerator.createFlatItemModel(item, "_" + projArray[0].getName(), ModModels.DEADBEAT_CROSSBOW_MAIN_CHARGE)),
                                mainChargeList
                                ),
                        ItemModelUtils.conditional(
                                new DeadbeatCrossbowChargingProperty(),
                                ItemModelUtils.rangeSelect(
                                        new DeadbeatCrossbowPullProperty(),
                                        unbaked2,
                                        ItemModelUtils.override(unbaked3, 0.3F),
                                        ItemModelUtils.override(unbaked4, 0.6F),
                                        ItemModelUtils.override(unbaked5, 0.95F)),
                                unbaked
                        ),
                        ItemModelUtils.select(
                                new DeadbeatCrossbowSecondChargeTypeProperty(),
                                ItemModelUtils.plainModel(itemModelGenerator.createFlatItemModel(item, "_second_" + projArray[0].getName(), ModModels.DEADBEAT_CROSSBOW_MAIN_CHARGE)),
                                secondChargeList
                        ),
                        ItemModelUtils.select(
                                new DeadbeatCrossbowThirdChargeTypeProperty(),
                                ItemModelUtils.plainModel(itemModelGenerator.createFlatItemModel(item, "_third_" + projArray[0].getName(), ModModels.DEADBEAT_CROSSBOW_MAIN_CHARGE)),
                                thirdChargeList
                        )
                )
        );

        Arbalests.LOGGER.info("Finished output for < registerDeadbeatCrossbow2 >");

    }

    public final ResourceLocation uploadLayered(Item item, String prefix , String referenceModel, ItemModelGenerators itemModelGenerator, ResourceLocation... layers) {
        int amount = layers.length;

        TextureSlot[] textureKeys = new TextureSlot[amount];
        for (int i = 0; i < amount; i++){
            textureKeys[i] = TextureSlot.create("layer" + i);
        }

        ModelTemplate testModel = new ModelTemplate(Optional.of(ResourceLocation.fromNamespaceAndPath("arbalests","item/" + referenceModel )), Optional.empty(), textureKeys);

        return testModel.create(ModelLocationUtils.getModelLocation(item, prefix), layered(textureKeys, layers, amount), itemModelGenerator.modelOutput);
    }

    public static TextureMapping layered(TextureSlot[] textureKeys, ResourceLocation[] layers , int amount) {
        TextureMapping textureMap = new TextureMapping();
        for (int i = 0; i < amount; i++){
            textureMap.put(textureKeys[i], layers[i]);
            Arbalests.LOGGER.info("Texture Key : {} |  Layer : {}", textureKeys[i], layers[i]);
        }
        return textureMap;
    }

    private SelectItemModel.SwitchCase<DeadbeatCrossbowItem.Projectiles> unbaked_tinted_builder(
            Item item,
            String prefix,
            String parent,
            DeadbeatCrossbowItem.Projectiles projectile,
            ItemModelGenerators itemModelGenerator,
            ItemTintSource tintSource
    )
    {

        String[] layers = projectile.getLayers();
        ResourceLocation[] identifiers = new ResourceLocation[layers.length];
        for (int j = 0; j < layers.length; j++) {
            identifiers[j] = ModelLocationUtils.getModelLocation(item, prefix + projectile.getName() + "_" + layers[j]);
        }

        ItemModel.Unbaked unbaked = ItemModelUtils.tintedModel(
                uploadLayered(
                        item,
                        prefix + projectile.getName(),
                        parent,
                        itemModelGenerator,
                        identifiers
                ),
                tintSource
        );

        return ItemModelUtils.when(projectile, unbaked);

    }

    private SelectItemModel.SwitchCase<DeadbeatCrossbowItem.Projectiles> unbaked_variation_builder(
            Item item,
            String prefix,
            ModelTemplate parent,
            DeadbeatCrossbowItem.Projectiles projectile,
            ItemModelGenerators itemModelGenerator,
            VarSourceEnum varSourceEnum,
            SelectItemModelProperty<ItemVariation> variationSelectProperty
    ) {
        ArrayList<SelectItemModel.SwitchCase<ItemVariation>> variationList = new ArrayList<>();

        Arbalests.LOGGER.info("     Name : {}", prefix + projectile.getSerializedName() );
        ItemModel.Unbaked unbaked = ItemModelUtils.plainModel(itemModelGenerator.createFlatItemModel(item, prefix + projectile.getSerializedName(), parent));

        for (ItemVariation itemVariation : varSourceEnum.variationItems){
            Arbalests.LOGGER.info("         Variation Name : {}", prefix + projectile.getSerializedName() + "_" + itemVariation.getSerializedName() );
            variationList.add(ItemModelUtils.when(
                    itemVariation, ItemModelUtils.plainModel(itemModelGenerator.createFlatItemModel(item, prefix + "" + projectile.getSerializedName() + "_" + itemVariation.getSerializedName(), parent)))
            );
        }


        return ItemModelUtils.when(
                projectile,
                ItemModelUtils.select(
                        variationSelectProperty,
                        unbaked,
                        variationList
                )
        );
    }

    public String itemName(Item item){
        return (item.toString().split(":"))[1];
    }

    public enum VarSourceEnum{
        MUSIC(ModItems.COPPER_DISC,
                new CopperDiscProjectileVariationTypeProperty(),
                new CopperDiscSecondProjectileVariationTypeProperty(),
                new CopperDiscThirdProjectileVariationTypeProperty(),
                ItemVariation.D13,
                ItemVariation.D11,
                ItemVariation.D_BLOCKS,
                ItemVariation.D_CAT,
                ItemVariation.D_5,
                ItemVariation.D_CHIRP,
                ItemVariation.D_CREATOR,
                ItemVariation.D_CREATOR_MUSIC_BOX,
                ItemVariation.D_FAR,
                ItemVariation.D_MALL,
                ItemVariation.D_MELLOHI,
                ItemVariation.D_OTHERSIDE,
                ItemVariation.D_PIGSTEP,
                ItemVariation.D_PRECIPICE,
                ItemVariation.D_RELIC,
                ItemVariation.D_STAL,
                ItemVariation.D_STRAD,
                ItemVariation.D_WAIT,
                ItemVariation.D_WARD
        );

        Item item = null;
        ItemVariation[] variationItems;
        SelectItemModelProperty<ItemVariation> variationSelectProperty;
        SelectItemModelProperty<ItemVariation> variationSelectProperty2;
        SelectItemModelProperty<ItemVariation> variationSelectProperty3;

        VarSourceEnum( Item item, SelectItemModelProperty<ItemVariation> variationSelectProperty,SelectItemModelProperty<ItemVariation> variationSelectProperty2,SelectItemModelProperty<ItemVariation> variationSelectProperty3, ItemVariation ...variationItems){
            this.item = item;
            this.variationSelectProperty = variationSelectProperty;
            this.variationSelectProperty2 = variationSelectProperty2;
            this.variationSelectProperty3 = variationSelectProperty3;
            this.variationItems = variationItems;
        }

        public SelectItemModelProperty<ItemVariation> getVariationSelectProperty1(int n) {
            return variationSelectProperty;
        }
        public SelectItemModelProperty<ItemVariation> getVariationSelectProperty2(int n) {
            return variationSelectProperty2;
        }
        public SelectItemModelProperty<ItemVariation> getVariationSelectProperty3(int n) {
            return variationSelectProperty3;
        }
    }

    public enum tintSourceEnum{
        POTION(new MainChargePotionTintSource(), new SecondChargePotionTintSource(), new ThirdChargePotionTintSource());

        final ItemTintSource mainTintSource;
        final ItemTintSource secondTintSource;
        final ItemTintSource thirdTintSource;

        tintSourceEnum(ItemTintSource mainTintSource, ItemTintSource secondTintSource, ItemTintSource thirdTintSource){
            this.mainTintSource = mainTintSource;
            this.secondTintSource = secondTintSource;
            this.thirdTintSource = thirdTintSource;
        }

        public ItemTintSource getMainTintSource() {
            return mainTintSource;
        }

        public ItemTintSource getSecondTintSource() {
            return secondTintSource;
        }

        public ItemTintSource getThirdTintSource() {
            return thirdTintSource;
        }

    }

}
//?}
//?} else {
/*public class ModModelProvider {
}
*///?}
