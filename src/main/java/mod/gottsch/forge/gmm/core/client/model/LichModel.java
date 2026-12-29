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
import mod.gottsch.forge.gmm.core.entity.monster.mage.Lich;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.RenderType;

/**
 * A crowned skeleton in open robes, leaning on a staff. It has no legs to see, so it glides. It casts with its right hand.
 *
 * @author Mark Gottschling on 12/29/2026
 */
public class LichModel<T extends Lich> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "lich"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart belt;
    private final ModelPart cape;
    private final FingeredArm right;
    private final FingeredArm left;

    public LichModel(ModelPart root) {
        // each side of a loose sheet has its own picture, so the far side must not be drawn
        super(RenderType::entityCutout);
        this.root = root;
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.belt = this.body.getChild("belt");
        this.cape = this.body.getChild("cape");
        this.right = new FingeredArm(this.body, "right_", -1.0F);
        this.left = new FingeredArm(this.body, "left_", 1.0F);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(44, 56).addBox(-5.0F, 0.0F, -2.5F, 10.0F, 12.0F, 6.0F)
                .texOffs(86, 0).addBox(-7.5F, -0.8F, -4.5F, 15.0F, 13.0F, 9.0F)
                .texOffs(222, 0).addBox(-7.2F, -0.6F, -4.2F, 0.0F, 12.0F, 8.0F)
                .texOffs(238, 0).addBox(7.2F, -0.6F, -4.2F, 0.0F, 12.0F, 8.0F)
                .texOffs(0, 90).addBox(-1.0F, 0.5F, -3.7F, 2.0F, 9.0F, 1.0F)
                .texOffs(226, 75).addBox(-1.5F, 11.0F, -1.5F, 3.0F, 8.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -18.0F, 0.0F, 0.08F, 0.0F, 0.0F));
        body.addOrReplaceChild("rib_0", CubeListBuilder.create()
                .texOffs(216, 100).addBox(-4.0F, 0.0F, -1.0F, 8.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 1.5F, -2.5F, 0.06F, 0.0F, 0.0F));
        body.addOrReplaceChild("rib_1", CubeListBuilder.create()
                .texOffs(234, 100).addBox(-4.0F, 0.0F, -1.0F, 8.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 3.9F, -2.5F, 0.06F, 0.0F, 0.0F));
        body.addOrReplaceChild("rib_2", CubeListBuilder.create()
                .texOffs(0, 108).addBox(-4.0F, 0.0F, -1.0F, 8.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 6.3F, -2.5F, 0.06F, 0.0F, 0.0F));
        body.addOrReplaceChild("rib_3", CubeListBuilder.create()
                .texOffs(18, 108).addBox(-3.0F, 0.0F, -1.0F, 6.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 8.7F, -2.5F, 0.06F, 0.0F, 0.0F));
        PartDefinition belt = body.addOrReplaceChild("belt", CubeListBuilder.create()
                .texOffs(180, 75).addBox(-7.0F, 0.0F, -4.5F, 14.0F, 3.0F, 9.0F)
                .texOffs(62, 75).addBox(-6.0F, -6.0F, -3.7F, 12.0F, 6.0F, 7.0F),
                PartPose.offset(0.0F, 18.0F, 0.0F));
        belt.addOrReplaceChild("buckle", CubeListBuilder.create()
                .texOffs(14, 100).addBox(-2.5F, -2.5F, -0.5F, 5.0F, 5.0F, 1.0F)
                .texOffs(96, 100).addBox(-1.5F, -1.5F, -1.1F, 3.0F, 3.0F, 1.0F),
                PartPose.offset(0.0F, 1.5F, -4.7F));
        belt.addOrReplaceChild("front_cloth", CubeListBuilder.create()
                .texOffs(134, 0).addBox(-6.5F, 0.0F, 0.0F, 13.0F, 21.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 2.7F, -4.65F, -0.08F, 0.0F, 0.0F));
        belt.addOrReplaceChild("rear_cloth", CubeListBuilder.create()
                .texOffs(160, 0).addBox(-6.5F, 0.0F, 0.0F, 13.0F, 21.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 2.7F, 4.65F, 0.14F, 0.0F, 0.0F));
        belt.addOrReplaceChild("right_cloth", CubeListBuilder.create()
                .texOffs(50, 0).addBox(0.0F, 0.0F, -4.5F, 0.0F, 21.0F, 9.0F),
                PartPose.offsetAndRotation(-6.9F, 2.7F, 0.0F, 0.0F, 0.0F, 0.12F));
        belt.addOrReplaceChild("left_cloth", CubeListBuilder.create()
                .texOffs(68, 0).addBox(0.0F, 0.0F, -4.5F, 0.0F, 21.0F, 9.0F),
                PartPose.offsetAndRotation(6.9F, 2.7F, 0.0F, 0.0F, 0.0F, -0.12F));
        belt.addOrReplaceChild("core", CubeListBuilder.create()
                .texOffs(186, 0).addBox(-5.0F, 0.0F, -4.0F, 10.0F, 13.0F, 8.0F),
                PartPose.offset(0.0F, 3.0F, 0.0F));
        body.addOrReplaceChild("cape", CubeListBuilder.create()
                .texOffs(8, 0).addBox(-10.5F, 0.0F, 0.0F, 21.0F, 40.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.4F, 0.14F, 0.0F, 0.0F));
        body.addOrReplaceChild("collar", CubeListBuilder.create()
                .texOffs(6, 90).addBox(-7.5F, -10.0F, 0.0F, 15.0F, 10.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 0.8F, 4.8F, -0.3F, 0.0F, 0.0F));
        body.addOrReplaceChild("right_collar", CubeListBuilder.create()
                .texOffs(76, 56).addBox(0.0F, -9.0F, -4.5F, 0.0F, 9.0F, 9.0F),
                PartPose.offsetAndRotation(-7.2F, 0.8F, 0.6F, 0.0F, 0.0F, -0.3F));
        body.addOrReplaceChild("left_collar", CubeListBuilder.create()
                .texOffs(94, 56).addBox(0.0F, -9.0F, -4.5F, 0.0F, 9.0F, 9.0F),
                PartPose.offsetAndRotation(7.2F, 0.8F, 0.6F, 0.0F, 0.0F, 0.3F));
        body.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(196, 90).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 5.0F, 3.0F),
                PartPose.offset(0.0F, -2.2F, 0.5F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 56).addBox(-5.5F, -12.0F, -6.0F, 11.0F, 8.0F, 11.0F)
                .texOffs(36, 90).addBox(-4.0F, -4.0F, -6.0F, 8.0F, 2.0F, 8.0F)
                .texOffs(32, 108).addBox(-5.5F, -9.8F, -6.6F, 11.0F, 1.0F, 1.0F)
                .texOffs(56, 108).addBox(-5.0F, -5.8F, -6.5F, 3.0F, 1.0F, 1.0F)
                .texOffs(64, 108).addBox(2.0F, -5.8F, -6.5F, 3.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -2.7F, -1.5F, -0.05F, 0.0F, 0.0F));
        head.addOrReplaceChild("teeth", CubeListBuilder.create()
                .texOffs(72, 108).addBox(-3.5F, 0.0F, -5.9F, 7.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, -2.0F, 0.0F));
        head.addOrReplaceChild("maw", CubeListBuilder.create()
                .texOffs(68, 90).addBox(-3.0F, 0.0F, -4.6F, 6.0F, 4.0F, 6.0F),
                PartPose.offset(0.0F, -2.2F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(92, 90).addBox(-4.0F, 0.0F, -7.3F, 8.0F, 2.0F, 8.0F)
                .texOffs(88, 108).addBox(-3.5F, -1.0F, -7.2F, 7.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -1.4F, 1.5F, 0.4F, 0.0F, 0.0F));
        PartDefinition crown = head.addOrReplaceChild("crown", CubeListBuilder.create()
                .texOffs(112, 56).addBox(-6.0F, -2.0F, -6.0F, 12.0F, 3.0F, 12.0F, new CubeDeformation(0.1F))
                .texOffs(104, 100).addBox(-1.5F, -1.8F, -6.9F, 3.0F, 3.0F, 1.0F),
                PartPose.offset(0.0F, -11.0F, -0.5F));
        crown.addOrReplaceChild("spike_0", CubeListBuilder.create()
                .texOffs(42, 100).addBox(-1.0F, -4.0F, -0.5F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.05F))
                .texOffs(26, 100).addBox(-0.5F, -9.0F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, -1.8F, -5.4F, 0.1F, 0.0F, 0.0F));
        crown.addOrReplaceChild("spike_1", CubeListBuilder.create()
                .texOffs(112, 100).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.05F))
                .texOffs(118, 100).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(-4.2F, -1.8F, -5.2F, 0.1F, 0.0F, -0.12F));
        crown.addOrReplaceChild("spike_2", CubeListBuilder.create()
                .texOffs(122, 100).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.05F))
                .texOffs(128, 100).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(4.2F, -1.8F, -5.2F, 0.1F, 0.0F, 0.12F));
        crown.addOrReplaceChild("spike_3", CubeListBuilder.create()
                .texOffs(48, 100).addBox(-0.5F, -3.0F, -1.0F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.05F))
                .texOffs(54, 100).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(-5.4F, -1.8F, 0.6F, 0.0F, 0.0F, -0.18F));
        crown.addOrReplaceChild("spike_4", CubeListBuilder.create()
                .texOffs(58, 100).addBox(-0.5F, -3.0F, -1.0F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.05F))
                .texOffs(64, 100).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(5.4F, -1.8F, 0.6F, 0.0F, 0.0F, 0.18F));
        crown.addOrReplaceChild("spike_5", CubeListBuilder.create()
                .texOffs(176, 100).addBox(-1.0F, -2.0F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.05F))
                .texOffs(132, 100).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(-3.3F, -1.8F, 5.3F, -0.1F, 0.0F, -0.1F));
        crown.addOrReplaceChild("spike_6", CubeListBuilder.create()
                .texOffs(182, 100).addBox(-1.0F, -2.0F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.05F))
                .texOffs(136, 100).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(3.3F, -1.8F, 5.3F, -0.1F, 0.0F, 0.1F));
        body.addOrReplaceChild("right_pauldron", CubeListBuilder.create()
                .texOffs(160, 56).addBox(-6.5F, -3.0F, -5.5F, 8.0F, 4.0F, 11.0F)
                .texOffs(124, 90).addBox(-5.0F, -5.0F, -4.0F, 6.0F, 2.0F, 8.0F),
                PartPose.offsetAndRotation(-7.3F, 0.2F, 0.0F, 0.0F, 0.0F, -0.25F));
        PartDefinition rightArm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(100, 75).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 10.0F, 3.0F)
                .texOffs(198, 56).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 9.0F, 6.0F),
                PartPose.offsetAndRotation(-9.0F, 1.5F, 0.0F, -0.15F, 0.0F, 0.12F));
        PartDefinition rightForearm = rightArm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                .texOffs(238, 75).addBox(-1.3F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F)
                .texOffs(242, 75).addBox(0.3F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 9.6F, 0.0F, -0.5F, 0.0F, -0.1F));
        PartDefinition rightSleeve = rightForearm.addOrReplaceChild("right_sleeve", CubeListBuilder.create()
                .texOffs(112, 75).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 6.0F, 7.0F, new CubeDeformation(0.1F)),
                PartPose.offset(0.0F, -0.8F, 0.0F));
        rightSleeve.addOrReplaceChild("right_sleeve_end", CubeListBuilder.create()
                .texOffs(208, 90).addBox(-3.5F, 0.0F, 0.0F, 7.0F, 8.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 5.8F, 3.5F, 0.35F, 0.0F, 0.0F));
        PartDefinition rightHand = rightForearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                .texOffs(222, 90).addBox(-1.0F, 0.0F, -2.5F, 2.0F, 3.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 9.6F, 0.0F, 0.1F, 0.0F, -0.1F));
        rightHand.addOrReplaceChild("right_finger_0", CubeListBuilder.create()
                .texOffs(68, 100).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.3F, 2.8F, -2.0F, 0.0F, 0.0F, -0.85F));
        rightHand.addOrReplaceChild("right_finger_1", CubeListBuilder.create()
                .texOffs(72, 100).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.3F, 2.8F, 0.0F, 0.0F, 0.0F, -0.85F));
        rightHand.addOrReplaceChild("right_finger_2", CubeListBuilder.create()
                .texOffs(76, 100).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.3F, 2.8F, 2.0F, 0.0F, 0.0F, -0.85F));
        rightHand.addOrReplaceChild("right_thumb", CubeListBuilder.create()
                .texOffs(140, 100).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.4F, 0.8F, -2.8F, -0.45F, 0.0F, -0.6F));
        body.addOrReplaceChild("left_pauldron", CubeListBuilder.create()
                .texOffs(0, 75).addBox(-1.5F, -3.0F, -5.5F, 8.0F, 4.0F, 11.0F)
                .texOffs(152, 90).addBox(-1.0F, -5.0F, -4.0F, 6.0F, 2.0F, 8.0F),
                PartPose.offsetAndRotation(7.3F, 0.2F, 0.0F, 0.0F, 0.0F, 0.25F));
        PartDefinition leftArm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(140, 75).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 10.0F, 3.0F)
                .texOffs(38, 75).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 9.0F, 6.0F),
                PartPose.offsetAndRotation(9.0F, 1.5F, 0.0F, -0.15F, 0.0F, -0.12F));
        PartDefinition leftForearm = leftArm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                .texOffs(246, 75).addBox(-1.3F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F)
                .texOffs(250, 75).addBox(0.3F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 9.6F, 0.0F, -1.3F, 0.0F, 0.1F));
        PartDefinition leftSleeve = leftForearm.addOrReplaceChild("left_sleeve", CubeListBuilder.create()
                .texOffs(152, 75).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 6.0F, 7.0F, new CubeDeformation(0.1F)),
                PartPose.offset(0.0F, -0.8F, 0.0F));
        leftSleeve.addOrReplaceChild("left_sleeve_end", CubeListBuilder.create()
                .texOffs(236, 90).addBox(-3.5F, 0.0F, 0.0F, 7.0F, 8.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 5.8F, 3.5F, 1.3F, 0.0F, 0.0F));
        PartDefinition leftHand = leftForearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                .texOffs(0, 100).addBox(-1.0F, 0.0F, -2.5F, 2.0F, 3.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 9.6F, 0.0F, 0.1F, 0.0F, 0.1F));
        PartDefinition leftFinger0 = leftHand.addOrReplaceChild("left_finger_0", CubeListBuilder.create()
                .texOffs(144, 100).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(-0.3F, 2.7F, -2.0F, 0.0F, 0.0F, 1.65F));
        leftFinger0.addOrReplaceChild("left_fingertip_0", CubeListBuilder.create()
                .texOffs(188, 100).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(0.0F, 2.9F, 0.0F, 0.0F, 0.0F, 1.35F));
        PartDefinition leftFinger1 = leftHand.addOrReplaceChild("left_finger_1", CubeListBuilder.create()
                .texOffs(148, 100).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(-0.3F, 2.7F, 0.0F, 0.0F, 0.0F, 1.65F));
        leftFinger1.addOrReplaceChild("left_fingertip_1", CubeListBuilder.create()
                .texOffs(192, 100).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(0.0F, 2.9F, 0.0F, 0.0F, 0.0F, 1.35F));
        PartDefinition leftFinger2 = leftHand.addOrReplaceChild("left_finger_2", CubeListBuilder.create()
                .texOffs(152, 100).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(-0.3F, 2.7F, 2.0F, 0.0F, 0.0F, 1.65F));
        leftFinger2.addOrReplaceChild("left_fingertip_2", CubeListBuilder.create()
                .texOffs(196, 100).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(0.0F, 2.9F, 0.0F, 0.0F, 0.0F, 1.35F));
        leftHand.addOrReplaceChild("left_thumb", CubeListBuilder.create()
                .texOffs(156, 100).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(-0.4F, 0.1F, -2.2F, -0.2F, 0.0F, 1.35F));
        PartDefinition staff = leftHand.addOrReplaceChild("staff", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.0F, -25.0F, -1.0F, 2.0F, 54.0F, 2.0F, new CubeDeformation(-0.15F))
                .texOffs(200, 100).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.2F))
                .texOffs(208, 100).addBox(-1.0F, 5.0F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.2F)),
                PartPose.offsetAndRotation(-1.95F, 1.4F, -0.3F, 1.32F, 0.0F, 0.0F));
        PartDefinition staffHead = staff.addOrReplaceChild("staff_head", CubeListBuilder.create()
                .texOffs(180, 90).addBox(-2.0F, -6.0F, -2.0F, 4.0F, 5.0F, 4.0F)
                .texOffs(30, 100).addBox(-1.5F, -1.8F, -1.5F, 3.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -25.0F, 0.0F, 0.0F, 0.785F, 0.0F));
        PartDefinition claw0 = staffHead.addOrReplaceChild("claw_0", CubeListBuilder.create()
                .texOffs(80, 100).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(-1.8F, -1.4F, 0.0F, 0.0F, 0.0F, -0.35F));
        claw0.addOrReplaceChild("claw_tip_0", CubeListBuilder.create()
                .texOffs(160, 100).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.0F, 0.0F, 0.7F));
        PartDefinition claw1 = staffHead.addOrReplaceChild("claw_1", CubeListBuilder.create()
                .texOffs(84, 100).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(1.8F, -1.4F, 0.0F, 0.0F, 0.0F, 0.35F));
        claw1.addOrReplaceChild("claw_tip_1", CubeListBuilder.create()
                .texOffs(164, 100).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.0F, 0.0F, -0.7F));
        PartDefinition claw2 = staffHead.addOrReplaceChild("claw_2", CubeListBuilder.create()
                .texOffs(88, 100).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(0.0F, -1.4F, -1.8F, 0.35F, 0.0F, 0.0F));
        claw2.addOrReplaceChild("claw_tip_2", CubeListBuilder.create()
                .texOffs(168, 100).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, -0.7F, 0.0F, 0.0F));
        PartDefinition claw3 = staffHead.addOrReplaceChild("claw_3", CubeListBuilder.create()
                .texOffs(92, 100).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(0.0F, -1.4F, 1.8F, -0.35F, 0.0F, 0.0F));
        claw3.addOrReplaceChild("claw_tip_3", CubeListBuilder.create()
                .texOffs(172, 100).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.7F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root.getAllParts().forEach(ModelPart::resetPose);
        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        this.head.xRot += headPitch * Mth.DEG_TO_RAD;

        float pace = Math.min(1.0F, limbSwingAmount * 2.0F);
        this.body.xRot += pace * 0.08F;
        this.body.y += Mth.sin(ageInTicks * 0.06F) * 0.6F;
        sway(this.belt.getChild("front_cloth"), ageInTicks, 0.0F, pace * 0.12F);
        sway(this.belt.getChild("rear_cloth"), ageInTicks, 2.0F, pace * 0.15F);
        sway(this.cape, ageInTicks, 3.0F, pace * 0.16F);
        this.belt.getChild("right_cloth").zRot += Mth.sin(ageInTicks * 0.07F) * 0.04F;
        this.belt.getChild("left_cloth").zRot -= Mth.sin(ageInTicks * 0.07F + 1.0F) * 0.04F;

        // the staff arm swings less
        float swing = Mth.cos(limbSwing * 0.4F) * pace;
        this.right.pose(swing * 0.6F, ageInTicks, false);
        this.left.swing(-swing * 0.2F - this.body.xRot, ageInTicks);
        float partialTick = ageInTicks - entity.tickCount;
        float cast = entity.getCastPose(partialTick);
        if (cast > 0.0F) {
            this.right.reach(cast, headPitch * Mth.DEG_TO_RAD - this.body.xRot, this.head.yRot, ageInTicks);
            this.head.getChild("jaw").xRot += cast * (0.2F + Mth.sin(ageInTicks * 0.8F) * 0.12F);
        }
        if (this.attackTime > 0.0F) {
            this.body.yRot += Mth.sin(Mth.sqrt(this.attackTime) * Mth.TWO_PI) * 0.2F;
            this.right.arm.xRot -= Mth.sin(this.attackTime * Mth.PI) * 1.6F;
        }
        // the sleeve hangs from the elbow
        ModelPart sleeve = this.right.forearm.getChild("right_sleeve").getChild("right_sleeve_end");
        sleeve.xRot = Mth.clamp(-this.right.arm.xRot - this.right.forearm.xRot - this.body.xRot, 0.1F, 1.6F);

        float fallen = entity.getCollapse(partialTick);
        if (fallen > 0.0F) {
            this.body.y += fallen * 31.0F;
            this.head.xRot += fallen * 0.9F;
            this.head.zRot += fallen * 0.5F;
            this.right.arm.zRot += fallen * 1.2F;
            this.left.arm.zRot -= fallen * 1.2F;
        }
    }

    private static void sway(ModelPart cloth, float age, float phase, float stream) {
        cloth.xRot += Mth.sin(age * 0.07F + phase) * 0.04F + stream;
    }
}
