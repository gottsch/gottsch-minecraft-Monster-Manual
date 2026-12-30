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
import mod.gottsch.forge.gmm.core.entity.monster.vermin.Stirge;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.EnumSet;

/**
 * A small body with a needle beak, four bat-like wings and a belly that swells as it drinks. 64x32.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class StirgeModel<T extends Stirge> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "stirge"), "main");
    /** Height of the middle of the body, in blocks from the feet. */
    public static final float CENTRE_HEIGHT = 0.2F;

    private final ModelPart root;
    private final ModelPart stirge;
    private final ModelPart belly;
    private final ModelPart head;
    private final ModelPart[] rightWings = new ModelPart[2];
    private final ModelPart[] leftWings = new ModelPart[2];
    private final ModelPart[] legs = new ModelPart[4];

    public StirgeModel(ModelPart root) {
        this.root = root;
        this.stirge = root.getChild("stirge");
        this.belly = this.stirge.getChild("belly");
        this.head = this.stirge.getChild("head");
        this.rightWings[0] = this.stirge.getChild("right_wing");
        this.rightWings[1] = this.stirge.getChild("right_hind_wing");
        this.leftWings[0] = this.stirge.getChild("left_wing");
        this.leftWings[1] = this.stirge.getChild("left_hind_wing");
        this.legs[0] = this.stirge.getChild("right_front_leg");
        this.legs[1] = this.stirge.getChild("left_front_leg");
        this.legs[2] = this.stirge.getChild("right_hind_leg");
        this.legs[3] = this.stirge.getChild("left_hind_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition stirge = root.addOrReplaceChild("stirge", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.5F, -1.5F, -2.0F, 3.0F, 3.0F, 4.0F), PartPose.offset(0.0F, 20.8F, 0.0F));
        stirge.addOrReplaceChild("belly", CubeListBuilder.create()
                .texOffs(14, 0).addBox(-2.0F, -1.7F, 0.0F, 4.0F, 4.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 1.4F));
        PartDefinition head = stirge.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 9).addBox(-1.3F, -1.3F, -2.6F, 2.6F, 2.6F, 3.0F), PartPose.offset(0.0F, -0.3F, -1.8F));
        head.addOrReplaceChild("beak", CubeListBuilder.create()
                .texOffs(12, 9).addBox(-0.5F, -0.5F, -5.0F, 1.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.5F, -2.3F, 0.15F, 0.0F, 0.0F));

        // flat, and one face only: seen from both sides, where two would share a plane and shimmer
        stirge.addOrReplaceChild("right_wing", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-9.0F, 0.0F, -2.5F, 9.0F, 0.0F, 5.0F, EnumSet.of(Direction.DOWN)), PartPose.offset(-1.0F, -1.4F, -0.8F));
        stirge.addOrReplaceChild("left_wing", CubeListBuilder.create().mirror()
                .texOffs(0, 16).addBox(0.0F, 0.0F, -2.5F, 9.0F, 0.0F, 5.0F, EnumSet.of(Direction.DOWN)), PartPose.offset(1.0F, -1.4F, -0.8F));
        stirge.addOrReplaceChild("right_hind_wing", CubeListBuilder.create()
                .texOffs(0, 22).addBox(-6.0F, 0.0F, -2.0F, 6.0F, 0.0F, 4.0F, EnumSet.of(Direction.DOWN)), PartPose.offset(-1.0F, -1.2F, 2.0F));
        stirge.addOrReplaceChild("left_hind_wing", CubeListBuilder.create().mirror()
                .texOffs(0, 22).addBox(0.0F, 0.0F, -2.0F, 6.0F, 0.0F, 4.0F, EnumSet.of(Direction.DOWN)), PartPose.offset(1.0F, -1.2F, 2.0F));

        stirge.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                .texOffs(26, 9).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offset(-1.0F, 1.2F, -1.3F));
        stirge.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                .texOffs(26, 9).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offset(1.0F, 1.2F, -1.3F));
        stirge.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                .texOffs(26, 9).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offset(-1.0F, 1.2F, 1.2F));
        stirge.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                .texOffs(26, 9).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offset(1.0F, 1.2F, 1.2F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        // back to the rest pose every frame, so nothing below accumulates
        this.root.getAllParts().forEach(ModelPart::resetPose);
        boolean attached = entity.isAttached();
        boolean roosting = entity.isRoosting();

        float swell = 1.0F + 0.55F * entity.getFullness();
        if (attached) {
            swell += Mth.sin(ageInTicks * 0.6F) * 0.05F;
        }
        this.belly.xScale = swell;
        this.belly.yScale = swell;
        this.belly.zScale = 1.0F + (swell - 1.0F) * 0.6F;

        if (roosting || attached || entity.isStunned()) {
            // folded back along the body on a victim, hanging down under a ceiling, splayed on the floor
            float fold = entity.isStunned() ? 0.5F : roosting ? 0.35F : 1.25F;
            float droop = entity.isStunned() ? 0.25F : roosting ? -1.2F : -0.35F;
            poseWings(0, fold, droop);
            poseWings(1, fold * 0.8F, droop * 1.15F);
        } else {
            float beat = Mth.sin(ageInTicks * 1.7F);
            poseWings(0, 0.1F, -0.15F - beat * 0.75F);
            poseWings(1, 0.25F, -0.15F + beat * 0.6F);
            this.stirge.y += beat * 0.25F;
            this.stirge.xRot = -0.15F;
            this.head.xRot = Mth.clamp(headPitch, -40.0F, 40.0F) * Mth.DEG_TO_RAD + 0.15F;
            this.head.yRot = Mth.clamp(netHeadYaw, -45.0F, 45.0F) * Mth.DEG_TO_RAD;
        }
        for (int i = 0; i < this.legs.length; i++) {
            float side = (i & 1) == 0 ? 1.0F : -1.0F;
            float dangle = Mth.sin(ageInTicks * 0.2F + i * 1.7F) * 0.12F;
            // reaching ahead to hold on, tucked up to hang, trailing to fly
            this.legs[i].xRot = attached ? -1.2F : roosting ? 2.6F : 0.6F + dangle;
            this.legs[i].zRot = side * (attached ? 0.45F : 0.25F);
        }
    }

    private void poseWings(int pair, float fold, float lift) {
        this.rightWings[pair].yRot = fold;
        this.leftWings[pair].yRot = -fold;
        this.rightWings[pair].zRot = -lift;
        this.leftWings[pair].zRot = lift;
    }
}
