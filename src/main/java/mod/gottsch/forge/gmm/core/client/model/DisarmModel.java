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
 * Disarm: a horseshoe magnet along Z, open end first, with a spark across it.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class DisarmModel extends EntityModel<Entity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "disarm"), "main");

    private final ModelPart magnet;
    private final ModelPart spark;

    public DisarmModel(ModelPart root) {
        this.magnet = root.getChild("magnet");
        this.spark = root.getChild("spark");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("magnet", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.0F, -1.0F, -3.0F, 4.0F, 2.0F, 2.0F)
                .texOffs(0, 4).addBox(-4.0F, -1.0F, -3.0F, 2.0F, 2.0F, 7.0F)
                .texOffs(0, 4).addBox(2.0F, -1.0F, -3.0F, 2.0F, 2.0F, 7.0F)
                .texOffs(18, 4).addBox(-4.0F, -1.0F, 4.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(18, 4).addBox(2.0F, -1.0F, 4.0F, 2.0F, 2.0F, 2.0F), PartPose.ZERO);
        root.addOrReplaceChild("spark", CubeListBuilder.create()
                .texOffs(0, 13).addBox(-2.0F, -0.5F, 4.0F, 4.0F, 1.0F, 1.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 16);
    }

    public ModelPart magnet() {
        return this.magnet;
    }

    public ModelPart spark() {
        return this.spark;
    }

    @Override
    public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        this.magnet.render(poseStack, buffer, light, overlay, r, g, b, a);
        this.spark.render(poseStack, buffer, light, overlay, r, g, b, a);
    }
}
