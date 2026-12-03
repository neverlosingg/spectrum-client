/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.util.render;

import best.spectrum.client.event.WorldRenderEvent;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleFunction;

import static best.spectrum.client.util.render.ShapeGeometry.Mesh;
import static best.spectrum.client.util.render.ShapeGeometry.TAU;
import static best.spectrum.client.util.render.ShapeGeometry.X;
import static best.spectrum.client.util.render.ShapeGeometry.Y;
import static best.spectrum.client.util.render.ShapeGeometry.Z;
import static best.spectrum.client.util.render.ShapeGeometry.circle;
import static best.spectrum.client.util.render.ShapeGeometry.distinct;
import static best.spectrum.client.util.render.ShapeGeometry.hasArea;
import static best.spectrum.client.util.render.ShapeGeometry.onPlane;
import static best.spectrum.client.util.render.ShapeGeometry.perpendicular;
import static best.spectrum.client.util.render.ShapeGeometry.positive;
import static best.spectrum.client.util.render.ShapeGeometry.unit;

public final class Renderer3d {
    private static final RenderType WORLD_LINES = renderType("lines", true, false);
    private static final RenderType THROUGH_LINES = renderType("lines_through_blocks", true, true);
    private static final RenderType WORLD_FACES = renderType("faces", false, false);
    private static final RenderType THROUGH_FACES = renderType("faces_through_blocks", false, true);
    private static final int CURVE_STEPS = 32;
    private static final int LATITUDE_STEPS = 16;
    private static final float LINE_WIDTH = 2;

    private final SubmitNodeCollector collector;
    private final Vec3 camera;
    private final boolean improvedTransparency;
    private final PoseStack pose = new PoseStack();

    public Renderer3d(WorldRenderEvent event) {
        collector = event.collector();
        camera = event.cameraState().pos;
        improvedTransparency = event.improvedTransparency();
    }

    public void cuboid(AABB box, int color, boolean throughBlocks) {
        box(box.getCenter(), X.scale(box.getXsize() / 2), Y.scale(box.getYsize() / 2),
                Z.scale(box.getZsize() / 2), false, color, throughBlocks);
    }

    public void wireCuboid(AABB box, int color, boolean throughBlocks) {
        box(box.getCenter(), X.scale(box.getXsize() / 2), Y.scale(box.getYsize() / 2),
                Z.scale(box.getZsize() / 2), true, color, throughBlocks);
    }

    public void rotatedCuboid(Vec3 center, Vec3 halfSize, Quaternionfc rotation, int color, boolean throughBlocks) {
        rotatedBox(center, halfSize, rotation, false, color, throughBlocks);
    }

    public void wireRotatedCuboid(Vec3 center, Vec3 halfSize, Quaternionfc rotation, int color,
                                  boolean throughBlocks) {
        rotatedBox(center, halfSize, rotation, true, color, throughBlocks);
    }

    private void rotatedBox(Vec3 center, Vec3 halfSize, Quaternionfc rotation, boolean wire, int color,
                            boolean throughBlocks) {
        box(center, new Vec3(rotation.transform(new Vector3f(1, 0, 0))).scale(halfSize.x),
                new Vec3(rotation.transform(new Vector3f(0, 1, 0))).scale(halfSize.y),
                new Vec3(rotation.transform(new Vector3f(0, 0, 1))).scale(halfSize.z), wire, color, throughBlocks);
    }

    private void box(Vec3 center, Vec3 x, Vec3 y, Vec3 z, boolean wire, int color, boolean throughBlocks) {
        if (x.lengthSqr() == 0 || y.lengthSqr() == 0 || z.lengthSqr() == 0) {
            return;
        }
        Mesh mesh = new Mesh(wire);
        mesh.box(center, x, y, z);
        submit(mesh, color, throughBlocks);
    }

    public void blockFace(BlockPos block, Direction face, int color, boolean throughBlocks) {
        blockFace(block, face, false, color, throughBlocks);
    }

    public void outlineBlockFace(BlockPos block, Direction face, int color, boolean throughBlocks) {
        blockFace(block, face, true, color, throughBlocks);
    }

    private void blockFace(BlockPos block, Direction face, boolean outline, int color, boolean throughBlocks) {
        Vec3 normal = Vec3.atLowerCornerOf(face.getUnitVec3i());
        Vec3 center = Vec3.atCenterOf(block).add(normal.scale(0.502));
        Vec3 u = perpendicular(normal).scale(0.5);
        Vec3 v = normal.cross(u);
        Vec3 a = onPlane(center, u, v, -1, -1);
        Vec3 b = onPlane(center, u, v, 1, -1);
        Vec3 c = onPlane(center, u, v, 1, 1);
        Vec3 d = onPlane(center, u, v, -1, 1);
        if (outline) {
            polyline(List.of(a, b, c, d, a), color, throughBlocks);
        } else {
            quad(a, b, c, d, color, throughBlocks);
        }
    }

    /** Draws the edges of a voxel shape defined relative to the given block. */
    public void voxelOutline(BlockPos block, VoxelShape shape, int color, boolean throughBlocks) {
        Vec3 origin = Vec3.atLowerCornerOf(block);
        Mesh mesh = new Mesh(true);
        shape.forAllEdges((x1, y1, z1, x2, y2, z2) ->
                mesh.segment(origin.add(x1, y1, z1), origin.add(x2, y2, z2)));
        submit(mesh, color, throughBlocks);
    }

    public void sphere(Vec3 center, double radius, int color, boolean throughBlocks) {
        ellipsoid(center, new Vec3(radius, radius, radius), color, throughBlocks);
    }

    public void wireSphere(Vec3 center, double radius, int color, boolean throughBlocks) {
        if (!positive(radius)) {
            return;
        }
        Mesh mesh = new Mesh(true);
        mesh.polyline(Arrays.asList(circle(center, X, Y, radius)));
        mesh.polyline(Arrays.asList(circle(center, Y, Z, radius)));
        mesh.polyline(Arrays.asList(circle(center, Z, X, radius)));
        submit(mesh, color, throughBlocks);
    }

    public void ellipsoid(Vec3 center, Vec3 radii, int color, boolean throughBlocks) {
        if (!positive(radii.x) || !positive(radii.y) || !positive(radii.z)) {
            return;
        }
        Mesh mesh = new Mesh(false);
        Vec3[] previous = circle(center.add(0, -radii.y, 0), X, Z, 0);
        Vec3 u = X.scale(radii.x);
        Vec3 v = Z.scale(radii.z);
        for (int i = 1; i <= LATITUDE_STEPS; i++) {
            double latitude = Math.PI * (i / (double) LATITUDE_STEPS - 0.5);
            Vec3[] next = circle(center.add(0, radii.y * Math.sin(latitude), 0), u, v,
                    i == LATITUDE_STEPS ? 0 : Math.cos(latitude));
            mesh.stitch(previous, next);
            previous = next;
        }
        submit(mesh, color, throughBlocks);
    }

    public void cylinder(Vec3 start, Vec3 end, double radius, int color, boolean throughBlocks) {
        axialSolid(start, end, radius, 0, radius, color, throughBlocks);
    }

    public void pipe(Vec3 start, Vec3 end, double innerRadius, double outerRadius, int color, boolean throughBlocks) {
        if (positive(innerRadius) && innerRadius < outerRadius) {
            axialSolid(start, end, outerRadius, innerRadius, outerRadius, color, throughBlocks);
        }
    }

    public void cone(Vec3 base, Vec3 tip, double radius, int color, boolean throughBlocks) {
        axialSolid(base, tip, radius, 0, 0, color, throughBlocks);
    }

    private void axialSolid(Vec3 start, Vec3 end, double outerRadius, double innerRadius, double endRadius,
                            int color, boolean throughBlocks) {
        if (!positive(outerRadius) || !start.isFinite() || !end.isFinite() || !distinct(start, end)) {
            return;
        }
        Vec3 axis = unit(end.subtract(start));
        Vec3 u = perpendicular(axis);
        Vec3 v = axis.cross(u);
        Vec3[] a = circle(start, u, v, outerRadius);
        Vec3[] b = circle(end, u, v, endRadius);
        Mesh mesh = new Mesh(false);
        mesh.stitch(a, b);
        if (innerRadius > 0) {
            Vec3[] innerA = circle(start, u, v, innerRadius);
            Vec3[] innerB = circle(end, u, v, innerRadius);
            mesh.stitch(innerB, innerA);
            mesh.stitch(innerA, a);
            mesh.stitch(b, innerB);
        } else {
            mesh.fan(start, a);
            mesh.fan(end, b);
        }
        submit(mesh, color, throughBlocks);
    }

    /** The endpoints are the centers of the hemispherical caps. */
    public void capsule(Vec3 start, Vec3 end, double radius, int color, boolean throughBlocks) {
        if (!positive(radius) || !start.isFinite() || !end.isFinite()) {
            return;
        }
        if (!distinct(start, end)) {
            sphere(start, radius, color, throughBlocks);
            return;
        }
        Vec3 axis = unit(end.subtract(start));
        Vec3 u = perpendicular(axis);
        Vec3 v = axis.cross(u);
        Mesh mesh = new Mesh(false);
        int capSteps = LATITUDE_STEPS / 2;
        Vec3[] previous = circle(start.subtract(axis.scale(radius)), u, v, 0);
        for (int i = 1; i <= LATITUDE_STEPS + 1; i++) {
            boolean endCap = i > capSteps;
            Vec3 center = endCap ? end : start;
            int latitudeStep = endCap ? i - capSteps - 1 : i - capSteps;
            double latitude = Math.PI * latitudeStep / LATITUDE_STEPS;
            Vec3[] next = circle(center.add(axis.scale(radius * Math.sin(latitude))), u, v,
                    latitudeStep == capSteps ? 0 : radius * Math.cos(latitude));
            mesh.stitch(previous, next);
            previous = next;
        }
        submit(mesh, color, throughBlocks);
    }

    public void line(Vec3 start, Vec3 end, int color, boolean throughBlocks) {
        Mesh mesh = new Mesh(true);
        mesh.segment(start, end);
        submit(mesh, color, throughBlocks);
    }

    public void ray(Vec3 origin, Vec3 direction, double length, int color, boolean throughBlocks) {
        if (positive(length)) {
            line(origin, origin.add(unit(direction).scale(length)), color, throughBlocks);
        }
    }

    public void polyline(List<Vec3> points, int color, boolean throughBlocks) {
        Mesh mesh = new Mesh(true);
        mesh.polyline(points);
        submit(mesh, color, throughBlocks);
    }

    public void quadraticBezier(Vec3 start, Vec3 control, Vec3 end, int color, boolean throughBlocks) {
        curve(t -> start.lerp(control, t).lerp(control.lerp(end, t), t), color, throughBlocks);
    }

    public void cubicBezier(Vec3 start, Vec3 control1, Vec3 control2, Vec3 end, int color, boolean throughBlocks) {
        curve(t -> {
            Vec3 middle = control1.lerp(control2, t);
            return start.lerp(control1, t).lerp(middle, t).lerp(middle.lerp(control2.lerp(end, t), t), t);
        }, color, throughBlocks);
    }

    private void curve(DoubleFunction<Vec3> sample, int color, boolean throughBlocks) {
        Vec3[] points = new Vec3[CURVE_STEPS + 1];
        Arrays.setAll(points, i -> sample.apply(i / (double) CURVE_STEPS));
        polyline(Arrays.asList(points), color, throughBlocks);
    }

    /** The two radius vectors define the arc's plane, with angles in radians. */
    public void arc(Vec3 center, Vec3 u, Vec3 v, double start, double sweep, int color, boolean throughBlocks) {
        if (validSweep(start, sweep) && hasArea(center, center.add(u), center.add(v))) {
            polyline(Arrays.asList(ShapeGeometry.arc(center, u, v, start, clampSweep(sweep))), color, throughBlocks);
        }
    }

    public void arrow(Vec3 start, Vec3 tip, double headLength, int color, boolean throughBlocks) {
        if (!positive(headLength) || !start.isFinite() || !tip.isFinite() || !distinct(start, tip)) {
            return;
        }
        Vec3 delta = tip.subtract(start);
        Vec3 axis = unit(delta);
        double length = Math.min(headLength, delta.length());
        Vec3 base = tip.subtract(axis.scale(length));
        Vec3 side = perpendicular(axis).scale(length / 2);
        Mesh mesh = new Mesh(true);
        mesh.segment(start, tip);
        mesh.segment(tip, base.add(side));
        mesh.segment(tip, base.subtract(side));
        submit(mesh, color, throughBlocks);
    }

    public void tube(List<Vec3> path, double radius, int color, boolean throughBlocks) {
        if (!positive(radius)) {
            return;
        }
        Mesh mesh = new Mesh(false);
        mesh.tube(path, radius);
        submit(mesh, color, throughBlocks);
    }

    public void triangle(Vec3 a, Vec3 b, Vec3 c, int color, boolean throughBlocks) {
        Mesh mesh = new Mesh(false);
        mesh.triangle(a, b, c);
        submit(mesh, color, throughBlocks);
    }

    public void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color, boolean throughBlocks) {
        Mesh mesh = new Mesh(false);
        mesh.quad(a, b, c, d);
        submit(mesh, color, throughBlocks);
    }

    /** Vertices are supplied in perimeter order on a convex plane. */
    public void convexPolygon(List<Vec3> points, int color, boolean throughBlocks) {
        Mesh mesh = new Mesh(false);
        if (points.size() >= 3) {
            Vec3 first = points.getFirst();
            Vec3 previous = first;
            for (Vec3 point : points) {
                mesh.triangle(first, previous, point);
                previous = point;
            }
        }
        submit(mesh, color, throughBlocks);
    }

    /** The two vectors describe the rectangle's half-extents in world space. */
    public void roundedRectangle(Vec3 center, Vec3 u, Vec3 v, double radius, int color, boolean throughBlocks) {
        double halfWidth = u.length();
        double halfHeight = v.length();
        if (!positive(halfWidth) || !positive(halfHeight) || !Double.isFinite(radius)) {
            return;
        }
        radius = Math.clamp(radius, 0, Math.min(halfWidth, halfHeight));
        Vec3 x = unit(u);
        Vec3 y = unit(v);
        Mesh mesh = new Mesh(false);
        List<Vec3> rim = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            Vec3 corner = onPlane(center, x, y, (i == 0 || i == 3 ? 1 : -1) * (halfWidth - radius),
                    (i < 2 ? 1 : -1) * (halfHeight - radius));
            rim.addAll(Arrays.asList(ShapeGeometry.arc(corner, x.scale(radius), y.scale(radius),
                    i * Math.PI / 2, Math.PI / 2)));
        }
        rim.add(rim.getFirst());
        mesh.fan(center, rim.toArray(Vec3[]::new));
        submit(mesh, color, throughBlocks);
    }

    /** The two vectors describe the disc plane. Only their directions are used. */
    public void disc(Vec3 center, Vec3 u, Vec3 v, double radius, int color, boolean throughBlocks) {
        if (positive(radius)) {
            ellipse(center, unit(u).scale(radius), unit(v).scale(radius), color, throughBlocks);
        }
    }

    public void ellipse(Vec3 center, Vec3 u, Vec3 v, int color, boolean throughBlocks) {
        sector(center, u, v, 0, TAU, color, throughBlocks);
    }

    /** The radius vectors describe the outer ellipse, and innerFraction scales the hole. */
    public void ring(Vec3 center, Vec3 u, Vec3 v, double innerFraction, int color, boolean throughBlocks) {
        if (innerFraction >= 0 && innerFraction < 1 && hasArea(center, center.add(u), center.add(v))) {
            Mesh mesh = new Mesh(false);
            mesh.stitch(circle(center, u, v, innerFraction), circle(center, u, v, 1));
            submit(mesh, color, throughBlocks);
        }
    }

    public void sector(Vec3 center, Vec3 u, Vec3 v, double start, double sweep, int color, boolean throughBlocks) {
        if (validSweep(start, sweep) && hasArea(center, center.add(u), center.add(v))) {
            Mesh mesh = new Mesh(false);
            mesh.fan(center, ShapeGeometry.arc(center, u, v, start, clampSweep(sweep)));
            submit(mesh, color, throughBlocks);
        }
    }

    public void grid(Vec3 center, Vec3 u, Vec3 v, int columns, int rows, int color, boolean throughBlocks) {
        if (columns <= 0 || rows <= 0 || !hasArea(center, center.add(u), center.add(v))) {
            return;
        }
        Mesh mesh = new Mesh(true);
        for (long i = 0; i <= columns; i++) {
            double fraction = 2.0 * i / columns - 1;
            mesh.segment(onPlane(center, u, v, fraction, -1), onPlane(center, u, v, fraction, 1));
        }
        for (long i = 0; i <= rows; i++) {
            double fraction = 2.0 * i / rows - 1;
            mesh.segment(onPlane(center, u, v, -1, fraction), onPlane(center, u, v, 1, fraction));
        }
        submit(mesh, color, throughBlocks);
    }

    private static boolean validSweep(double start, double sweep) {
        return Double.isFinite(start) && Double.isFinite(sweep) && sweep != 0;
    }

    private static double clampSweep(double sweep) {
        return Math.clamp(sweep, -TAU, TAU);
    }

    private void submit(Mesh mesh, int color, boolean throughBlocks) {
        if ((color >>> 24) == 0 || mesh.vertices.isEmpty()) {
            return;
        }
        RenderType type = mesh.lines ? (throughBlocks ? THROUGH_LINES : WORLD_LINES)
                : (throughBlocks ? THROUGH_FACES : WORLD_FACES);
        SubmitNodeCollector.CustomGeometryRenderer geometry = (ignored, vertices) -> {
            if (mesh.lines) {
                for (int i = 0; i < mesh.vertices.size(); i += 2) {
                    Vec3 a = mesh.vertices.get(i);
                    Vec3 b = mesh.vertices.get(i + 1);
                    Vec3 direction = unit(b.subtract(a));
                    lineVertex(vertices, a, direction, color);
                    lineVertex(vertices, b, direction, color);
                }
            } else {
                for (Vec3 point : mesh.vertices) {
                    vertex(vertices, point, color);
                }
            }
        };
        // Vanilla custom submissions are only drawn in classic transparency.
        // Route the same geometry into the active translucent world phase.
        if (collector.order(0) instanceof SubmitNodeCollection nodes) {
            CustomFeatureRenderer.Submit node = new CustomFeatureRenderer.Submit(pose.last().copy(), type, geometry);
            if (improvedTransparency) {
                nodes.oitTranslucent.submit(node);
            } else {
                nodes.afterTerrain.submit(node);
            }
        } else {
            collector.submitCustomGeometry(pose, type, geometry);
        }
    }

    private VertexConsumer vertex(VertexConsumer vertices, Vec3 point, int color) {
        return vertices.addVertex((float) (point.x - camera.x), (float) (point.y - camera.y),
                (float) (point.z - camera.z)).setColor(color);
    }

    private void lineVertex(VertexConsumer vertices, Vec3 point, Vec3 direction, int color) {
        vertex(vertices, point, color).setNormal((float) direction.x, (float) direction.y, (float) direction.z)
                .setLineWidth(LINE_WIDTH);
    }

    private static RenderType renderType(String name, boolean lines, boolean throughBlocks) {
        RenderPipeline classic = pipeline(name, lines, throughBlocks, null);
        OitStage[] stages = OitStage.values();
        RenderPipeline[] improved = new RenderPipeline[stages.length];
        Arrays.setAll(improved, i -> pipeline(name, lines, throughBlocks, stages[i]));
        return RenderType.create("spectrum_" + name, RenderSetup.builder(
                stage -> stage == null ? classic : improved[stage.ordinal()]).createRenderSetup());
    }

    private static RenderPipeline pipeline(String name, boolean lines, boolean throughBlocks, OitStage stage) {
        String shader = lines ? "core/rendertype_lines" : "core/position_color";
        RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                .withLocation(Identifier.fromNamespaceAndPath("spectrum",
                        "pipeline/" + name + (stage == null ? "" : "_" + stage.name().toLowerCase(Locale.ROOT))))
                .withVertexShader(shader)
                .withFragmentShader(shader)
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withVertexBinding(0, lines ? DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH
                        : DefaultVertexFormat.POSITION_COLOR)
                .withPrimitiveTopology(lines ? PrimitiveTopology.LINES : PrimitiveTopology.TRIANGLES)
                .withCull(false);
        if (lines) {
            builder.withBindGroupLayout(BindGroupLayouts.FOG);
        }
        if (stage == null) {
            builder.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT));
        } else {
            builder.withSnippet(switch (stage) {
                case DEPTH_BOUNDS -> RenderPipelines.OIT_DEPTH_BOUNDS_SNIPPET;
                case TRANSMITTANCE -> RenderPipelines.OIT_TRANSMITTANCE_SNIPPET;
                case ACCUMULATE -> RenderPipelines.OIT_ACCUMULATE_SNIPPET;
            });
        }
        return builder.withDepthStencilState(new DepthStencilState(
                throughBlocks ? CompareOp.ALWAYS_PASS : CompareOp.GREATER_THAN_OR_EQUAL, false)).build();
    }
}
