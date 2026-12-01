/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.util.render;

import net.minecraft.world.phys.Vec3;
import org.joml.Vector2d;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class ShapeGeometry {
    static final double TAU = 2 * Math.PI;
    static final int CIRCLE_STEPS = 32;
    static final Vec3 X = new Vec3(1, 0, 0);
    static final Vec3 Y = new Vec3(0, 1, 0);
    static final Vec3 Z = new Vec3(0, 0, 1);
    private static final double EPSILON_SQUARED = 1e-20;
    private static final int[][] BOX_FACES = {
            {0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1},
            {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}
    };
    private static final Vector2d[] CIRCLE = new Vector2d[CIRCLE_STEPS];

    static {
        Arrays.setAll(CIRCLE, i -> ellipsePoint(i * TAU / CIRCLE_STEPS));
    }

    private ShapeGeometry() {
    }

    static Vector2d ellipsePoint(double angle) {
        return new Vector2d(Math.cos(angle), Math.sin(angle));
    }

    static int arcSteps(double sweep) {
        return Math.clamp((int) Math.ceil(Math.abs(sweep) * CIRCLE_STEPS / TAU), 1, CIRCLE_STEPS);
    }

    static Vec3 onPlane(Vec3 center, Vec3 u, Vec3 v, double x, double y) {
        return center.add(u.scale(x)).add(v.scale(y));
    }

    static Vec3 unit(Vec3 vector) {
        double length = vector.length();
        return length > 0 && Double.isFinite(length) ? vector.scale(1 / length) : Vec3.ZERO;
    }

    static Vec3 perpendicular(Vec3 unitAxis) {
        return unit(unitAxis.cross(Math.abs(unitAxis.y) < 0.9 ? Y : X));
    }

    static Vec3[] arc(Vec3 center, Vec3 u, Vec3 v, double start, double sweep) {
        start %= TAU;
        int steps = arcSteps(sweep);
        Vec3[] points = new Vec3[steps + 1];
        for (int i = 0; i <= steps; i++) {
            Vector2d point = ellipsePoint(start + sweep * i / steps);
            points[i] = onPlane(center, u, v, point.x, point.y);
        }
        if (Math.abs(sweep) == TAU) {
            points[steps] = points[0];
        }
        return points;
    }

    static Vec3[] circle(Vec3 center, Vec3 u, Vec3 v, double radius) {
        Vec3[] points = new Vec3[CIRCLE_STEPS + 1];
        if (radius == 0) {
            Arrays.fill(points, center);
        } else {
            for (int i = 0; i < CIRCLE_STEPS; i++) {
                points[i] = onPlane(center, u, v, radius * CIRCLE[i].x, radius * CIRCLE[i].y);
            }
            points[CIRCLE_STEPS] = points[0];
        }
        return points;
    }

    static boolean positive(double value) {
        return value > 0 && Double.isFinite(value);
    }

    static boolean distinct(Vec3 a, Vec3 b) {
        return a.distanceToSqr(b) > EPSILON_SQUARED;
    }

    static boolean hasArea(Vec3 a, Vec3 b, Vec3 c) {
        Vec3 ab = b.subtract(a);
        Vec3 ac = c.subtract(a);
        double areaSquared = ab.cross(ac).lengthSqr();
        return Double.isFinite(areaSquared) && areaSquared > EPSILON_SQUARED * ab.lengthSqr() * ac.lengthSqr();
    }

    static final class Mesh {
        final boolean lines;
        final List<Vec3> vertices = new ArrayList<>();

        Mesh(boolean lines) {
            this.lines = lines;
        }

        void segment(Vec3 a, Vec3 b) {
            if (a.isFinite() && b.isFinite() && distinct(a, b)) {
                vertices.add(a);
                vertices.add(b);
            }
        }

        void polyline(List<Vec3> points) {
            Vec3 previous = null;
            for (Vec3 point : points) {
                if (previous != null) {
                    segment(previous, point);
                }
                previous = point;
            }
        }

        void triangle(Vec3 a, Vec3 b, Vec3 c) {
            if (hasArea(a, b, c)) {
                vertices.add(a);
                vertices.add(b);
                vertices.add(c);
            }
        }

        void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
            triangle(a, b, c);
            triangle(a, c, d);
        }

        void fan(Vec3 center, Vec3[] rim) {
            for (int i = 1; i < rim.length; i++) {
                triangle(center, rim[i - 1], rim[i]);
            }
        }

        void stitch(Vec3[] a, Vec3[] b) {
            assert a.length == b.length;
            for (int i = 1; i < a.length; i++) {
                quad(a[i - 1], a[i], b[i], b[i - 1]);
            }
        }

        void tube(List<Vec3> path, double radius) {
            List<Vec3> points = new ArrayList<>();
            for (Vec3 point : path) {
                if (!point.isFinite()) {
                    return;
                }
                if (points.isEmpty() || distinct(points.getLast(), point)) {
                    points.add(point);
                }
            }
            if (points.size() < 2) {
                return;
            }
            Vec3 tangent = unit(points.get(1).subtract(points.getFirst()));
            Vec3 u = perpendicular(tangent);
            Vec3[] previous = circle(points.getFirst(), u, tangent.cross(u), radius);
            fan(points.getFirst(), previous);
            for (int i = 1; i < points.size(); i++) {
                Vec3 incoming = unit(points.get(i).subtract(points.get(i - 1)));
                Vec3 nextTangent = incoming;
                if (i + 1 < points.size()) {
                    Vec3 outgoing = unit(points.get(i + 1).subtract(points.get(i)));
                    Vec3 bisector = unit(incoming.add(outgoing));
                    if (bisector.lengthSqr() > 0) {
                        nextTangent = bisector;
                    }
                }

                // Transport the ring frame through the bend to avoid twisting the tube.
                Vec3 turn = tangent.cross(nextTangent);
                double cosine = tangent.dot(nextTangent);
                if (cosine > -0.999999) {
                    u = unit(u.add(turn.cross(u)).add(turn.cross(turn.cross(u)).scale(1 / (1 + cosine))));
                } else {
                    u = perpendicular(nextTangent);
                }
                tangent = nextTangent;
                Vec3[] next = circle(points.get(i), u, tangent.cross(u), radius);
                stitch(previous, next);
                previous = next;
            }
            fan(points.getLast(), previous);
        }

        void box(Vec3 center, Vec3 x, Vec3 y, Vec3 z) {
            Vec3[] corners = new Vec3[8];
            for (int i = 0; i < corners.length; i++) {
                corners[i] = onPlane(center, x, y, (i & 1) == 0 ? -1 : 1, (i & 2) == 0 ? -1 : 1)
                        .add(z.scale((i & 4) == 0 ? -1 : 1));
            }
            if (lines) {
                for (int i = 0; i < corners.length; i++) {
                    for (int axis = 1; axis <= 4; axis <<= 1) {
                        if ((i & axis) == 0) {
                            segment(corners[i], corners[i | axis]);
                        }
                    }
                }
            } else {
                for (int[] face : BOX_FACES) {
                    quad(corners[face[0]], corners[face[1]], corners[face[2]], corners[face[3]]);
                }
            }
        }
    }
}
