/*
 * This file is part of gottsch's Monster Manual.
 * Copyright (c) 2026 Mark Gottschling (gottsch)
 *
 * gottsch's Monster Manual is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * gottsch's Monster Manual is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with gottsch's Monster Manual.  If not, see <http://www.gnu.org/licenses/lgpl>.
 */
package mod.gottsch.forge.gmm.core.client.model;

import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.entity.monster.Banshee;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.EnumSet;
import java.util.Set;

/**
 * A gaunt woman with a jaw that drops too far, long hair, and a ragged dress that ends in nothing.
 * Partly see-through (the texture's alpha).
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class BansheeModel<T extends Banshee> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "banshee"), "main");

    private static final Set<Direction> FRONT = EnumSet.of(Direction.NORTH);
    private static final Set<Direction> SIDE = EnumSet.of(Direction.WEST);

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart backHair;
    private final ModelPart backHairEnds;
    private final ModelPart underHair;
    private final ModelPart underHairEnds;
    private final ModelPart rightLock;
    private final ModelPart leftLock;
    private final ModelPart body;
    private final ModelPart skirt;
    private final ModelPart hem;
    private final ModelPart rightArm;
    private final ModelPart leftArm;

    public BansheeModel(ModelPart root) {
        super(RenderType::entityTranslucent);
        this.root = root;
        this.head = root.getChild("head");
        this.jaw = this.head.getChild("jaw");
        this.backHair = this.head.getChild("back_hair");
        this.backHairEnds = this.backHair.getChild("back_hair_ends");
        this.underHair = this.head.getChild("under_hair");
        this.underHairEnds = this.underHair.getChild("under_hair_ends");
        this.rightLock = this.head.getChild("right_lock");
        this.leftLock = this.head.getChild("left_lock");
        this.body = root.getChild("body");
        this.skirt = this.body.getChild("skirt");
        this.hem = this.skirt.getChild("hem");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, -8.0F, -3.5F, 7.0F, 6.0F, 7.0F)
                .texOffs(0, 13).addBox(-4.0F, -8.5F, -3.25F, 8.0F, 5.0F, 8.0F), PartPose.ZERO);
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(28, 0).addBox(-3.0F, 0.0F, -5.75F, 6.0F, 2.0F, 6.0F), PartPose.offset(0.0F, -2.0F, 2.5F));
        // The long hair is flat sheets. Each has one face only: this render type shows it from both sides, and
        // two faces in one plane would flicker.
        PartDefinition backHair = head.addOrReplaceChild("back_hair", CubeListBuilder.create()
                .texOffs(32, 8).addBox(-4.0F, 0.0F, 0.0F, 8.0F, 7.0F, 0.0F, FRONT), PartPose.offset(0.0F, -5.0F, 4.3F));
        backHair.addOrReplaceChild("back_hair_ends", CubeListBuilder.create()
                .texOffs(32, 15).addBox(-4.0F, 0.0F, 0.0F, 8.0F, 9.0F, 0.0F, FRONT), PartPose.offset(0.0F, 7.0F, 0.0F));
        PartDefinition underHair = head.addOrReplaceChild("under_hair", CubeListBuilder.create()
                .texOffs(40, 8).addBox(-3.5F, 0.0F, 0.0F, 7.0F, 7.0F, 0.0F, FRONT), PartPose.offset(0.0F, -5.0F, 3.0F));
        underHair.addOrReplaceChild("under_hair_ends", CubeListBuilder.create()
                .texOffs(40, 15).addBox(-3.5F, 0.0F, 0.0F, 7.0F, 6.0F, 0.0F, FRONT), PartPose.offset(0.0F, 7.0F, 0.0F));
        head.addOrReplaceChild("right_lock", CubeListBuilder.create()
                .texOffs(52, 7).addBox(0.0F, 0.0F, -3.0F, 0.0F, 12.0F, 5.0F, SIDE), PartPose.offset(-4.15F, -5.0F, 0.0F));
        head.addOrReplaceChild("left_lock", CubeListBuilder.create()
                .texOffs(52, 7).addBox(0.0F, 0.0F, -3.0F, 0.0F, 12.0F, 5.0F, SIDE), PartPose.offset(4.15F, -5.0F, 0.0F));

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 26).addBox(-3.5F, 0.0F, -2.0F, 7.0F, 9.0F, 4.0F), PartPose.ZERO);
        PartDefinition skirt = body.addOrReplaceChild("skirt", CubeListBuilder.create()
                .texOffs(22, 26).addBox(-4.0F, 0.0F, -2.5F, 8.0F, 7.0F, 5.0F), PartPose.offset(0.0F, 8.0F, 0.0F));
        skirt.addOrReplaceChild("hem", CubeListBuilder.create()
                .texOffs(0, 41).addBox(-4.5F, 0.0F, -3.0F, 9.0F, 8.0F, 6.0F), PartPose.offset(0.0F, 6.0F, 0.0F));

        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(48, 26).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 10.0F, 3.0F)
                .texOffs(46, 41).addBox(-1.5F, 8.5F, -1.5F, 3.0F, 3.0F, 3.0F)
                .texOffs(30, 41).addBox(-2.0F, -1.75F, -2.0F, 4.0F, 7.0F, 4.0F), PartPose.offset(-5.0F, 1.75F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().mirror()
                .texOffs(48, 26).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 10.0F, 3.0F)
                .texOffs(46, 41).addBox(-1.5F, 8.5F, -1.5F, 3.0F, 3.0F, 3.0F)
                .texOffs(30, 41).addBox(-2.0F, -1.75F, -2.0F, 4.0F, 7.0F, 4.0F), PartPose.offset(5.0F, 1.75F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(T banshee, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float partialTick = ageInTicks - banshee.tickCount;
        float draw = banshee.getDrawPose(partialTick);
        float scream = banshee.getScreamPose(partialTick);
        float drift = Math.min(1.0F, limbSwingAmount);

        this.root.y = Mth.sin(ageInTicks * 0.08F) * 0.8F - 0.8F;

        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        this.head.xRot = headPitch * Mth.DEG_TO_RAD - 0.55F * draw + 0.1F * scream;
        this.jaw.xRot = 0.08F + 0.2F * draw + 0.75F * scream + 0.06F * scream * Mth.sin(ageInTicks * 1.7F);
        // the hair hangs whatever the head does, and blows back when she screams
        float hang = -this.head.xRot * 0.6F + 0.3F * drift + 0.5F * scream;
        float stream = 0.05F + 0.05F * drift + 0.12F * scream; // how much the ends whip about
        this.backHair.xRot = 0.1F + hang + 0.05F * Mth.sin(ageInTicks * 0.1F);
        this.backHairEnds.xRot = 0.15F * drift + 0.2F * scream + stream * Mth.sin(ageInTicks * 0.1F - 1.0F)
                + 0.12F * scream * Mth.sin(ageInTicks * 0.9F);
        this.underHair.xRot = 0.04F + hang * 0.8F + 0.04F * Mth.sin(ageInTicks * 0.1F - 0.5F);
        this.underHairEnds.xRot = 0.1F * drift + 0.15F * scream + stream * Mth.sin(ageInTicks * 0.1F - 1.6F);
        this.rightLock.xRot = hang * 0.6F + 0.03F * Mth.sin(ageInTicks * 0.09F);
        this.leftLock.xRot = hang * 0.6F + 0.03F * Mth.sin(ageInTicks * 0.09F + 1.2F);
        this.rightLock.zRot = 0.04F + 0.12F * scream + 0.03F * Mth.sin(ageInTicks * 0.08F);
        this.leftLock.zRot = -0.04F - 0.12F * scream + 0.03F * Mth.sin(ageInTicks * 0.08F);

        // the dress trails behind her
        this.body.xRot = 0.15F * drift - 0.2F * draw + 0.15F * scream;
        this.skirt.xRot = 0.08F + 0.3F * drift + 0.06F * Mth.sin(ageInTicks * 0.09F);
        this.hem.xRot = 0.1F + 0.35F * drift + 0.1F * Mth.sin(ageInTicks * 0.09F - 0.9F);
        this.hem.zRot = 0.05F * Mth.sin(ageInTicks * 0.07F);

        float sway = 0.06F * Mth.sin(ageInTicks * 0.09F);
        float claw = Mth.sin(this.attackTime * Mth.PI);
        float reach = -0.45F + 0.75F * draw - 0.15F * scream;
        this.rightArm.xRot = reach + sway - 1.5F * claw;
        this.leftArm.xRot = reach - sway - 1.1F * claw;
        this.rightArm.zRot = 0.08F + 0.35F * draw + 0.3F * scream;
        this.leftArm.zRot = -this.rightArm.zRot;
        this.rightArm.yRot = -0.4F * claw;
        this.leftArm.yRot = 0.4F * claw;
    }

    @Override
    public ModelPart root() {
        return this.root;
    }
}
