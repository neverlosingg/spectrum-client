/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.util.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.variant.GuiRenderPipelineVariant;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2f;

public final class Renderer2d {
    public static final int TOP_LEFT = 1;
    public static final int TOP_RIGHT = 1 << 1;
    public static final int BOTTOM_RIGHT = 1 << 2;
    public static final int BOTTOM_LEFT = 1 << 3;
    public static final int ALL_CORNERS = TOP_LEFT | TOP_RIGHT | BOTTOM_RIGHT | BOTTOM_LEFT;

    private static final VertexFormat VERTEX_FORMAT = VertexFormat.builder(0)
            .addAttribute("Position", GpuFormat.RGB32_FLOAT)
            .addAttribute("Color", GpuFormat.RGBA8_UNORM)
            .addAttribute("UV0", GpuFormat.RG32_FLOAT)
            .addAttribute("UV1", GpuFormat.RG16_SINT)
            .addAttribute("UV3", GpuFormat.RG32_FLOAT)
            .addAttribute("LineWidth", GpuFormat.R32_FLOAT)
            .build();
    private static final GuiPipeline PIPELINE = GuiPipeline.of(() -> RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath("spectrum", "pipeline/renderer_2d"))
            .withVertexShader(Identifier.fromNamespaceAndPath("spectrum", "core/gui_shape_transform"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("spectrum", "core/gui_shape_coverage"))
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withColorTargetState(GuiRenderPipelineVariant.DEFAULT.colorTargetState())
            .withVertexBinding(0, VERTEX_FORMAT)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withCull(false)
            .build());

    private final GuiGraphicsExtractor graphics;

    public Renderer2d(GuiGraphicsExtractor graphics) {
        this.graphics = graphics;
    }

    public void quad(float x, float y, float width, float height, int color) {
        roundedQuad(x, y, width, height, 0, 0, color);
    }

    public void roundedQuad(float x, float y, float width, float height, float radius, int corners, int color) {
        rectangle(x, y, width, height, radius, corners, 0, color);
    }

    public void outlineQuad(float x, float y, float width, float height, float strokeWidth, int color) {
        outlineRoundedQuad(x, y, width, height, 0, 0, strokeWidth, color);
    }

    public void outlineRoundedQuad(float x, float y, float width, float height, float radius, int corners,
                                   float strokeWidth, int color) {
        if (strokeWidth > 0) {
            rectangle(x, y, width, height, radius, corners, strokeWidth, color);
        }
    }

    public void ellipse(float centerX, float centerY, float radiusX, float radiusY, int color) {
        submit(centerX, centerY, radiusX, radiusY, 0, 0, 0, 0, true, color);
    }

    public void circle(float centerX, float centerY, float radius, int color) {
        ellipse(centerX, centerY, radius, radius, color);
    }

    public void line(float x1, float y1, float x2, float y2, float width, int color) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float radius = width * 0.5f;
        float halfLength = (float) (Math.hypot(dx, dy) * 0.5);
        float angle = (float) Math.atan2(dy, dx);
        submit(x1 + dx * 0.5f, y1 + dy * 0.5f, halfLength + radius, radius, angle,
                radius, ALL_CORNERS, 0, false, color);
    }

    private void rectangle(float x, float y, float width, float height, float radius, int corners, float strokeWidth,
                           int color) {
        float halfWidth = width * 0.5f;
        float halfHeight = height * 0.5f;
        submit(x + halfWidth, y + halfHeight, halfWidth, halfHeight, 0, radius, corners, strokeWidth, false, color);
    }

    private void submit(float centerX, float centerY, float halfWidth, float halfHeight, float angle,
                        float radius, int corners, float strokeWidth, boolean ellipse, int color) {
        if (halfWidth <= 0 || halfHeight <= 0 || (color >>> 24) == 0
                || !Float.isFinite(centerX) || !Float.isFinite(centerY)
                || !Float.isFinite(halfWidth) || !Float.isFinite(halfHeight)
                || !Float.isFinite(radius) || !Float.isFinite(strokeWidth)) {
            return;
        }

        Matrix3x2f pose = new Matrix3x2f(graphics.pose()).translate(centerX, centerY);
        if (angle != 0) {
            pose.rotate(angle);
        }
        float determinant = Math.abs(pose.determinant());
        if (!(determinant > 0) || !Float.isFinite(determinant)) {
            return;
        }

        // Map a framebuffer pixel back into shape coordinates so the coverage ramp fits inside the mesh.
        float pixel = 1f / Minecraft.getInstance().getWindow().getGuiScale();
        float meshX = halfWidth + pixel * (Math.abs(pose.m11()) + Math.abs(pose.m10())) / determinant;
        float meshY = halfHeight + pixel * (Math.abs(pose.m00()) + Math.abs(pose.m01())) / determinant;
        float extentX = Math.abs(pose.m00()) * meshX + Math.abs(pose.m10()) * meshY;
        float extentY = Math.abs(pose.m01()) * meshX + Math.abs(pose.m11()) * meshY;
        if (!Float.isFinite(extentX) || !Float.isFinite(extentY)
                || !Float.isFinite(pose.m20()) || !Float.isFinite(pose.m21())) {
            return;
        }

        int left = Mth.floor(Math.max(0, pose.m20() - extentX));
        int top = Mth.floor(Math.max(0, pose.m21() - extentY));
        int right = Mth.ceil(Math.min(graphics.guiWidth(), pose.m20() + extentX));
        int bottom = Mth.ceil(Math.min(graphics.guiHeight(), pose.m21() + extentY));
        if (left >= right || top >= bottom) {
            return;
        }

        ScreenRectangle scissor = graphics.scissorStack.peek();
        ScreenRectangle bounds = new ScreenRectangle(left, top, right - left, bottom - top);
        if (scissor != null) {
            bounds = bounds.intersection(scissor);
            if (bounds == null) {
                return;
            }
        }

        float inradius = Math.min(halfWidth, halfHeight);
        graphics.guiRenderState.addGuiElement(new Shape(pose, meshX, meshY, halfWidth, halfHeight,
                Math.clamp(radius, 0, inradius), corners & ALL_CORNERS, strokeWidth < inradius ? strokeWidth : 0,
                ellipse, color, scissor, bounds));
    }

    private record Shape(Matrix3x2f pose, float meshX, float meshY, float halfWidth, float halfHeight,
                         float radius, int corners, float strokeWidth, boolean ellipse, int color,
                         ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState {
        @Override
        public GuiPipeline pipeline() {
            return PIPELINE;
        }

        @Override
        public TextureSetup textureSetup() {
            return TextureSetup.noTexture();
        }

        @Override
        public void buildVertices(VertexConsumer vertices) {
            assert strokeWidth >= 0 && strokeWidth < Math.min(halfWidth, halfHeight);
            vertex(vertices, -meshX, -meshY);
            vertex(vertices, -meshX, meshY);
            vertex(vertices, meshX, meshY);
            vertex(vertices, meshX, -meshY);
        }

        private void vertex(VertexConsumer vertices, float x, float y) {
            // This GUI pipeline uses a fixed depth, leaving the position's Z component available for the radius.
            vertices.addVertex(pose.m00() * x + pose.m10() * y + pose.m20(),
                            pose.m01() * x + pose.m11() * y + pose.m21(), radius)
                    .setColor(color)
                    .setUv(x, y)
                    .setUv1(corners, ellipse ? 1 : 0)
                    .setUv3(halfWidth, halfHeight)
                    .setLineWidth(strokeWidth);
        }
    }
}
