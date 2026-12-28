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
 * Ray of Frost: a long shard of ice along Z, in a halo of thin frost.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class RayOfFrostModel extends EntityModel<Entity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "ray_of_frost"), "main");

    private final ModelPart shard;
    private final ModelPart frost;

    public RayOfFrostModel(ModelPart root) {
        this.shard = root.getChild("shard");
        this.frost = root.getChild("frost");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("shard", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.0F, -1.0F, -4.0F, 2.0F, 2.0F, 8.0F)
                .texOffs(20, 0).addBox(-0.5F, -0.5F, 4.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(20, 5).addBox(-0.5F, -0.5F, -7.0F, 1.0F, 1.0F, 3.0F), PartPose.ZERO);
        root.addOrReplaceChild("frost", CubeListBuilder.create()
                .texOffs(0, 10).addBox(-2.5F, -0.5F, -3.0F, 5.0F, 1.0F, 4.0F)
                .texOffs(0, 16).addBox(-0.5F, -2.5F, -3.0F, 1.0F, 5.0F, 4.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 32);
    }

    public ModelPart shard() {
        return this.shard;
    }

    public ModelPart frost() {
        return this.frost;
    }

    @Override
    public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        this.shard.render(poseStack, buffer, light, overlay, r, g, b, a);
        this.frost.render(poseStack, buffer, light, overlay, r, g, b, a);
    }
}
