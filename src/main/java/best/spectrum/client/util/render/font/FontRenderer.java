/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.util.render.font;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.pipeline.variant.GuiRenderPipelineVariant;
import net.minecraft.client.renderer.state.WindowRenderState;
import net.minecraft.client.renderer.state.gui.GlyphRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2f;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.lwjgl.util.freetype.FreeType.FT_Done_FreeType;
import static org.lwjgl.util.freetype.FreeType.FT_Init_FreeType;

public final class FontRenderer {
    private static final GuiPipeline PIPELINE = GuiPipeline.of(() -> RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath("spectrum", "pipeline/gui_glyph"))
            .withVertexShader("core/position_tex_color")
            .withFragmentShader(Identifier.fromNamespaceAndPath("spectrum", "core/gui_glyph_coverage"))
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(GuiRenderPipelineVariant.DEFAULT.colorTargetState())
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withCull(false)
            .build());
    private static final int PHASES = 4;
    private static final int FIXED_POINT = 64;
    private static final int MAX_EM_PIXELS = 32_768;

    private static FontRenderer instance;

    private final long library;
    private final EnumMap<Weight, FreeTypeFace> faces = new EnumMap<>(Weight.class);
    private final GlyphAtlas atlas = new GlyphAtlas();

    private FontRenderer() {
        try (final MemoryStack stack = MemoryStack.stackPush()) {
            final PointerBuffer pointer = stack.mallocPointer(1);
            FreeTypeFace.check(FT_Init_FreeType(pointer), "initialize");
            library = pointer.get(0);
        }
    }

    public enum Weight {
        REGULAR(400), MEDIUM(500), BOLD(700);

        private final String filename;

        Weight(int cssWeight) {
            filename = "ibm-plex-mono-latin-" + cssWeight + "-normal.ttf";
        }
    }

    public record InkBounds(float left, float top, float right, float bottom) {
        public float width() {
            return right - left;
        }

        public float height() {
            return bottom - top;
        }
    }

    public static float width(String text, float size, Weight weight) {
        return width(text, size, weight, 0);
    }

    public static float width(String text, float size, Weight weight, float letterSpacing) {
        if (text.isEmpty() || !validSize(size)) {
            return 0;
        }

        FreeTypeFace face = font().face(weight);
        float advance = 0;
        int count = 0;
        for (int i = 0; i < text.length();) {
            int codepoint = text.codePointAt(i);
            i += Character.charCount(codepoint);
            if (invisibleFormat(codepoint)) {
                continue;
            }
            FreeTypeFace.Metrics glyph = face.metrics(codepoint);
            if (glyph != null) {
                advance += glyph.advance();
            } else {
                final BakedGlyph fallback = MinecraftGlyphs.find(codepoint);
                advance += fallback == null ? face.missing().advance()
                        : MinecraftGlyphs.advance(fallback, weight == Weight.BOLD);
            }
            count++;
        }
        return advance * size + Math.max(0, count - 1) * letterSpacing;
    }

    public static float baseline(float size, Weight weight, float lineHeight) {
        return lineHeight * 0.5f + font().face(weight).lineCenterToBaseline() * size;
    }

    public static InkBounds inkBounds(String text, float size, Weight weight) {
        return inkBounds(text, size, weight, 0);
    }

    public static InkBounds inkBounds(String text, float size, Weight weight, float letterSpacing) {
        if (text.isEmpty() || !validSize(size)) {
            return new InkBounds(0, 0, 0, 0);
        }

        FreeTypeFace face = font().face(weight);
        float advance = 0;
        final Bounds bounds = new Bounds();
        int count = 0;
        for (int i = 0; i < text.length();) {
            int codepoint = text.codePointAt(i);
            i += Character.charCount(codepoint);
            if (invisibleFormat(codepoint)) {
                continue;
            }
            FreeTypeFace.Metrics glyph = face.metrics(codepoint);
            float penX = advance * size + count++ * letterSpacing;
            if (glyph == null) {
                final BakedGlyph fallback = MinecraftGlyphs.find(codepoint);
                if (fallback != null) {
                    final TextRenderable visible = MinecraftGlyphs.renderable(fallback, weight == Weight.BOLD, 0xFFFFFFFF);
                    if (visible != null) {
                        float scale = MinecraftGlyphs.logicalScale(size);
                        bounds.include(penX + visible.left() * scale, visible.top() * scale,
                                penX + visible.right() * scale, visible.bottom() * scale);
                    }
                    advance += MinecraftGlyphs.advance(fallback, weight == Weight.BOLD);
                    continue;
                }
                glyph = face.missing();
            }
            if (glyph.width() > 0 && glyph.height() > 0) {
                bounds.include(penX + glyph.left() * size, glyph.top() * size,
                        penX + (glyph.left() + glyph.width()) * size, (glyph.top() + glyph.height()) * size);
            }
            advance += glyph.advance();
        }
        return bounds.left <= bounds.right ? new InkBounds(bounds.left, bounds.top, bounds.right, bounds.bottom)
                : new InkBounds(0, 0, 0, 0);
    }

    public static void draw(GuiGraphicsExtractor graphics, String text, float x, float baselineY, float size,
                            Weight weight, int argb) {
        draw(graphics, text, x, baselineY, size, weight, argb, 0);
    }

    public static void draw(GuiGraphicsExtractor graphics, String text, float x, float baselineY, float size,
                            Weight weight, int argb, float letterSpacing) {
        if ((argb >>> 24) == 0 || text.isEmpty() || !validSize(size) || !Float.isFinite(x)
                || !Float.isFinite(baselineY) || !Float.isFinite(letterSpacing)) {
            return;
        }

        final Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        final GameRenderer renderer = Minecraft.getInstance().gameRenderer;
        final WindowRenderState window = renderer.gameRenderState().windowRenderState;
        final RenderTarget target = renderer.mainRenderTarget();
        int guiWidth = graphics.guiWidth();
        int guiHeight = graphics.guiHeight();
        // The secondary GUI exposes the framebuffer extent. Vanilla divides that extent by GUI scale.
        int guiScale = guiWidth == window.width && guiHeight == window.height ? 1 : window.guiScale;
        float pixelX = (float) target.width * guiScale / window.width;
        float pixelY = (float) target.height * guiScale / window.height;
        float densityX = (float) Math.hypot(pose.m00() * pixelX, pose.m01() * pixelY);
        float densityY = (float) Math.hypot(pose.m10() * pixelX, pose.m11() * pixelY);
        if (!(densityX > 0 && densityY > 0) || size * Math.max(densityX, densityY) > MAX_EM_PIXELS) {
            return;
        }

        int emX = Math.max(FIXED_POINT, Mth.ceil(size * densityX * FIXED_POINT));
        int emY = Math.max(FIXED_POINT, Mth.ceil(size * densityY * FIXED_POINT));
        boolean axisAligned = pose.m00() > 0 && pose.m11() > 0 && pose.m01() == 0 && pose.m10() == 0;
        float offsetX = pose.m20() * pixelX;
        float offsetY = pose.m21() * pixelY;
        Placement vertical = placement(baselineY, densityY, offsetY, axisAligned);
        ScreenRectangle scissor = graphics.scissorStack.peek();
        ScreenRectangle viewport = new ScreenRectangle(0, 0, guiWidth, guiHeight);
        ScreenRectangle clip = scissor == null ? viewport : viewport.intersection(scissor);
        if (clip == null) {
            return;
        }

        FontRenderer font = font();
        FreeTypeFace face = font.face(weight);
        Map<GlyphAtlas.Page, Batch> batches = new LinkedHashMap<>();
        float advance = 0;
        int count = 0;
        for (int i = 0; i < text.length();) {
            int codepoint = text.codePointAt(i);
            i += Character.charCount(codepoint);
            if (invisibleFormat(codepoint)) {
                continue;
            }
            FreeTypeFace.Metrics metrics = face.metrics(codepoint);
            float penX = x + advance * size + count++ * letterSpacing;
            if (metrics == null) {
                final BakedGlyph fallback = MinecraftGlyphs.find(codepoint);
                if (fallback != null) {
                    final TextRenderable visible = MinecraftGlyphs.renderable(fallback, weight == Weight.BOLD, argb);
                    if (visible != null) {
                        submitBatches(graphics, pose, batches, argb, scissor, clip);
                        batches.clear();
                        float scale = MinecraftGlyphs.logicalScale(size);
                        final Matrix3x2f glyphPose = new Matrix3x2f(pose).translate(penX, baselineY).scale(scale);
                        submitMinecraftGlyph(graphics, glyphPose, visible, scissor, clip);
                    }
                    advance += MinecraftGlyphs.advance(fallback, weight == Weight.BOLD);
                    continue;
                }
                metrics = face.missing();
            }
            if (metrics.width() > 0 && metrics.height() > 0
                    && visible(metrics, penX, baselineY, size, pose, clip, pixelX, pixelY)) {
                Placement horizontal = placement(penX, densityX, offsetX, axisAligned);
                GlyphAtlas.Glyph glyph = font.atlas.get(face, metrics, emX, emY, horizontal.phase, vertical.phase);
                if (glyph != null) {
                    final Quad quad = new Quad(horizontal.origin + glyph.left() / densityX,
                            vertical.origin + glyph.top() / densityY, glyph.width() / densityX,
                            glyph.height() / densityY, glyph.u0(), glyph.v0(), glyph.u1(), glyph.v1());
                    batches.computeIfAbsent(glyph.page(), Batch::new).add(quad, pose);
                }
            }
            advance += metrics.advance();
        }
        submitBatches(graphics, pose, batches, argb, scissor, clip);
    }

    private static void submitBatches(GuiGraphicsExtractor graphics, Matrix3x2f pose, Map<GlyphAtlas.Page, Batch> batches,
                                      int argb, ScreenRectangle scissor, ScreenRectangle clip) {
        for (Batch batch : batches.values()) {
            ScreenRectangle bounds = batch.bounds.clip(clip);
            if (bounds != null) {
                graphics.guiRenderState.addGuiElement(new GlyphMesh(batch.page.textureSetup(), pose, batch.quads,
                        argb, scissor, bounds));
            }
        }
    }

    private static void submitMinecraftGlyph(GuiGraphicsExtractor graphics, Matrix3x2f glyphPose,
                                             TextRenderable renderable, ScreenRectangle scissor,
                                             ScreenRectangle clip) {
        final Bounds glyphBounds = new Bounds();
        glyphBounds.includeTransformed(renderable.left(), renderable.top(), renderable.right() - renderable.left(),
                renderable.bottom() - renderable.top(), glyphPose);
        ScreenRectangle bounds = glyphBounds.clip(clip);
        if (bounds != null) {
            final GlyphRenderState glyph = new GlyphRenderState(glyphPose, renderable, scissor);
            graphics.guiRenderState.addGuiElement(new MinecraftGlyphs.BoundedGlyph(glyph, bounds));
        }
    }

    public static void beginFrame() {
        if (instance != null) {
            instance.atlas.beginFrame();
        }
    }

    public static void close() {
        if (instance != null) {
            instance.atlas.close();
            instance.faces.values().forEach(FreeTypeFace::close);
            FT_Done_FreeType(instance.library);
            instance = null;
        }
    }

    private static FontRenderer font() {
        if (instance == null) {
            instance = new FontRenderer();
        }
        return instance;
    }

    private FreeTypeFace face(Weight weight) {
        return faces.computeIfAbsent(weight, key -> new FreeTypeFace(library, key.filename));
    }

    private static boolean validSize(float size) {
        return size > 0 && Float.isFinite(size);
    }

    private static boolean invisibleFormat(int codepoint) {
        return codepoint >= 0xAD && (Character.getType(codepoint) == Character.FORMAT
                || codepoint >= 0xFE00 && codepoint <= 0xFE0F
                || codepoint >= 0xE0100 && codepoint <= 0xE01EF);
    }

    private static boolean visible(FreeTypeFace.Metrics glyph, float x, float y, float size, Matrix3x2f pose,
                                   ScreenRectangle clip, float pixelX, float pixelY) {
        float width = glyph.width() * size;
        float height = glyph.height() * size;
        float centerX = x + glyph.left() * size + width * 0.5f;
        float centerY = y + glyph.top() * size + height * 0.5f;
        float clipX = pose.m00() * centerX + pose.m10() * centerY + pose.m20();
        float clipY = pose.m01() * centerX + pose.m11() * centerY + pose.m21();
        // Include the fractional raster placement and coverage padding at the viewport edge.
        float halfWidth = (Math.abs(pose.m00()) * width + Math.abs(pose.m10()) * height) * 0.5f + 2 / pixelX;
        float halfHeight = (Math.abs(pose.m01()) * width + Math.abs(pose.m11()) * height) * 0.5f + 2 / pixelY;
        return clipX + halfWidth > clip.left() && clipX - halfWidth < clip.right()
                && clipY + halfHeight > clip.top() && clipY - halfHeight < clip.bottom();
    }

    private static Placement placement(float position, float density, float offset, boolean align) {
        if (!align) {
            return new Placement(position, 0);
        }

        // Encode the fractional shift in FreeType's mask while the quad remains pixel-aligned.
        int subpixel = Math.round((position * density + offset) * PHASES);
        float origin = (Math.floorDiv(subpixel, PHASES) - offset) / density;
        int phase = Math.floorMod(subpixel, PHASES) * (FIXED_POINT / PHASES);
        return new Placement(origin, phase);
    }

    private record Placement(float origin, int phase) {
    }

    private record Quad(float x, float y, float width, float height, float u0, float v0, float u1, float v1) {
    }

    private static final class Bounds {
        private float left = Float.POSITIVE_INFINITY;
        private float top = Float.POSITIVE_INFINITY;
        private float right = Float.NEGATIVE_INFINITY;
        private float bottom = Float.NEGATIVE_INFINITY;

        void include(float left, float top, float right, float bottom) {
            this.left = Math.min(this.left, left);
            this.top = Math.min(this.top, top);
            this.right = Math.max(this.right, right);
            this.bottom = Math.max(this.bottom, bottom);
        }

        void includeTransformed(float left, float top, float width, float height, Matrix3x2f pose) {
            float centerX = left + width * 0.5f;
            float centerY = top + height * 0.5f;
            float x = pose.m00() * centerX + pose.m10() * centerY + pose.m20();
            float y = pose.m01() * centerX + pose.m11() * centerY + pose.m21();
            float halfWidth = (Math.abs(pose.m00()) * width + Math.abs(pose.m10()) * height) * 0.5f;
            float halfHeight = (Math.abs(pose.m01()) * width + Math.abs(pose.m11()) * height) * 0.5f;
            include(x - halfWidth, y - halfHeight, x + halfWidth, y + halfHeight);
        }

        ScreenRectangle clip(ScreenRectangle clip) {
            int x0 = Math.max(Mth.floor(left), clip.left());
            int y0 = Math.max(Mth.floor(top), clip.top());
            int x1 = Math.min(Mth.ceil(right), clip.right());
            int y1 = Math.min(Mth.ceil(bottom), clip.bottom());
            return x1 > x0 && y1 > y0 ? new ScreenRectangle(x0, y0, x1 - x0, y1 - y0) : null;
        }
    }

    private static final class Batch {
        private final GlyphAtlas.Page page;
        private final List<Quad> quads = new ArrayList<>();
        private final Bounds bounds = new Bounds();

        private Batch(GlyphAtlas.Page page) {
            this.page = page;
        }

        private void add(Quad quad, Matrix3x2f pose) {
            quads.add(quad);
            bounds.includeTransformed(quad.x, quad.y, quad.width, quad.height, pose);
        }
    }

    private record GlyphMesh(TextureSetup textureSetup, Matrix3x2f pose, List<Quad> quads, int color,
                             ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState {
        @Override
        public GuiPipeline pipeline() {
            return PIPELINE;
        }

        @Override
        public void buildVertices(VertexConsumer vertices) {
            for (Quad quad : quads) {
                float right = quad.x + quad.width;
                float bottom = quad.y + quad.height;
                vertex(vertices, quad.x, quad.y, quad.u0, quad.v0);
                vertex(vertices, quad.x, bottom, quad.u0, quad.v1);
                vertex(vertices, right, bottom, quad.u1, quad.v1);
                vertex(vertices, right, quad.y, quad.u1, quad.v0);
            }
        }

        private void vertex(VertexConsumer vertices, float x, float y, float u, float v) {
            vertices.addVertex(pose.m00() * x + pose.m10() * y + pose.m20(),
                            pose.m01() * x + pose.m11() * y + pose.m21(), 0)
                    .setUv(u, v)
                    .setColor(color);
        }
    }
}
