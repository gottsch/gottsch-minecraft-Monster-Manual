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

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mod.gottsch.forge.gmm.core.GMM;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/**
 * Withering Gaze: a dead eye looking along Z, trailing a shroud.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class WitheringGazeModel extends EntityModel<Entity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "withering_gaze"), "main");

    private final ModelPart eye;
    private final ModelPart shroud;

    public WitheringGazeModel(ModelPart root) {
        this.eye = root.getChild("eye");
        this.shroud = root.getChild("shroud");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("eye", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.5F, -2.5F, -2.5F, 5.0F, 5.0F, 5.0F)
                .texOffs(20, 0).addBox(-1.5F, -1.5F, 2.0F, 3.0F, 3.0F, 1.0F)
                .texOffs(20, 4).addBox(-0.5F, -1.0F, 2.2F, 1.0F, 2.0F, 1.0F), PartPose.ZERO);
        root.addOrReplaceChild("shroud", CubeListBuilder.create()
                .texOffs(0, 10).addBox(-3.5F, -3.5F, -4.0F, 7.0F, 7.0F, 6.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 32);
    }

    public ModelPart eye() {
        return this.eye;
    }

    public ModelPart shroud() {
        return this.shroud;
    }

    @Override
    public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        this.eye.render(poseStack, buffer, light, overlay, r, g, b, a);
        this.shroud.render(poseStack, buffer, light, overlay, r, g, b, a);
    }
}
