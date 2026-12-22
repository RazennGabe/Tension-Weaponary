package me.gv0id.arbalests.client.render.entity.model;

import me.gv0id.arbalests.Arbalests;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

public class HighlightModels
{

    public static ResourceLocation CIRCLE_HIGHLIGHT_TEXTURE = Arbalests.identifierOf("textures/entity/light_circle.png");

    public static ModelPart getCircleTexturedModelData() {
        MeshDefinition modelData = new MeshDefinition();
        PartDefinition modelPartData = modelData.getRoot();
        modelPartData.addOrReplaceChild("light_circle", CubeListBuilder.create().texOffs(0, 16).addBox(-16.0F, -16.0F, 0.0F, 32.0F, 32.0F, 0.0F, new CubeDeformation(0.01F)), PartPose.ZERO);
        return LayerDefinition.create(modelData, 32, 32).bakeRoot();
    }

    public static ResourceLocation FUSE_HIGHLIGHT_TEXTURE = Arbalests.identifierOf("textures/entity/fuse_light_circle.png");

    public static ResourceLocation SPECIAL_HIGHLIGHT_TEXTURE = Arbalests.identifierOf("textures/entity/light_special.png");

    public static ModelPart getSpecialTexturedModelData() {
        MeshDefinition modelData = new MeshDefinition();
        PartDefinition modelPartData = modelData.getRoot();
        modelPartData.addOrReplaceChild("light_special", CubeListBuilder.create().texOffs(0, 0).addBox(-16.0F, -16.0F, 0.0F, 32.0F, 32.0F, 0.0F, new CubeDeformation(0.01F)), PartPose.ZERO);
        return LayerDefinition.create(modelData, 32, 32).bakeRoot();
    }

    public static ModelPart getTaggedTextureModelData(){
        MeshDefinition modelData = new MeshDefinition();
        PartDefinition modelPartData = modelData.getRoot();
        modelPartData.addOrReplaceChild("tagged", CubeListBuilder.create().texOffs(0,0).addBox(-8.0F, -8.0F, 0F,16.0F,16.0F,0.0F, new CubeDeformation(10)), PartPose.ZERO);
        return LayerDefinition.create(modelData,16,16).bakeRoot();
    }
}
