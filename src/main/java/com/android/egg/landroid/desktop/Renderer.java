package com.android.egg.landroid.desktop;

import com.android.egg.landroid.Autopilot;
import com.android.egg.landroid.Container;
import com.android.egg.landroid.Landing;
import com.android.egg.landroid.Palette;
import com.android.egg.landroid.Planet;
import com.android.egg.landroid.Spark;
import com.android.egg.landroid.Spacecraft;
import com.android.egg.landroid.Star;
import com.android.egg.landroid.Universe;
import com.android.egg.landroid.Vec2;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.ArrayDeque;

/** Java2D port of VisibleUniverse.kt. */
public final class Renderer {
    private final boolean drawFlag;

    public Renderer(boolean drawFlag) {
        this.drawFlag = drawFlag;
    }

    public void draw(Graphics2D g, Universe u, int w, int h, float density, float zoom, int starPoints) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setColor(Palette.EIGENGRAU);
        g.fillRect(0, 0, w, h);
        g.setClip(0, 0, w, h);

        float visibleW = w / zoom;
        float visibleH = h / zoom;
        float left = u.follow.pos.x - visibleW * 0.5f;
        float top = u.follow.pos.y - visibleH * 0.5f;
        float right = left + visibleW;
        float bottom = top + visibleH;

        float gridStep = 1000f;
        while (gridStep * zoom < 32f * density) gridStep *= 10f;

        g.translate(w * 0.5, h * 0.5);
        g.scale(zoom, zoom);
        g.translate(-u.follow.pos.x, -u.follow.pos.y);

        // grid
        g.setColor(Palette.EIGENGRAU2);
        float x = (float) (Math.floor(left / gridStep) * gridStep);
        while (x < right) {
            boolean major = (x % (gridStep * 10f) == 0f);
            g.setStroke(new BasicStroke((major ? 3f : 1.5f) / zoom));
            g.draw(new java.awt.geom.Line2D.Float(x, top, x, bottom));
            x += gridStep;
        }
        float y = (float) (Math.floor(top / gridStep) * gridStep);
        while (y < bottom) {
            boolean major = (y % (gridStep * 10f) == 0f);
            g.setStroke(new BasicStroke((major ? 3f : 1.5f) / zoom));
            g.draw(new java.awt.geom.Line2D.Float(left, y, right, y));
            y += gridStep;
        }

        for (Object c : u.constraints) {
            if (c instanceof Landing) drawLanding(g, (Landing) c, zoom);
            else if (c instanceof Container) drawContainer(g, (Container) c, zoom);
        }

        drawStar(g, u.star, zoom, starPoints);

        for (Object e : u.entities) {
            if (e == u.star) continue;
            if (e instanceof Spark) drawSpark(g, (Spark) e, zoom);
            else if (e instanceof Planet) drawPlanet(g, (Planet) e, zoom);
        }

        if (u.ship.autopilot != null) drawAutopilot(g, u.ship.autopilot, zoom);
        drawSpacecraft(g, u.ship, zoom);
    }

    private void drawContainer(Graphics2D g, Container container, float zoom) {
        g.setColor(new Color(0x80, 0x00, 0x00));
        g.setStroke(new BasicStroke(1f / zoom, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                10f, new float[]{8f / zoom, 8f / zoom}, 0f));
        float r = container.radius;
        g.draw(new Ellipse2D.Float(-r, -r, 2f * r, 2f * r));
    }

    private void drawGravitationalField(Graphics2D g, Vec2 center, Planet planet, float zoom) {
        int rings = 8;
        for (int i = 0; i < rings; i++) {
            float force = lerp(200f, 0.01f, i / (float) rings);
            float r = (float) Math.sqrt(Universe.GRAVITATION * planet.mass
                    * Universe.SPACECRAFT_MASS / force);
            float alpha = lerp(0.5f, 0.1f, i / (float) rings);
            g.setColor(new Color(1f, 0f, 0f, alpha));
            g.setStroke(new BasicStroke(2f / zoom));
            g.draw(new Ellipse2D.Float(center.x - r, center.y - r, 2f * r, 2f * r));
        }
    }

    private void drawPlanet(Graphics2D g, Planet planet, float zoom) {
        float orbitRadius = planet.pos.distance(planet.orbitCenter);
        g.setColor(new Color(0f, 1f, 1f, 0.5f));
        g.setStroke(new BasicStroke(1f / zoom));
        g.draw(new Ellipse2D.Float(planet.orbitCenter.x - orbitRadius,
                planet.orbitCenter.y - orbitRadius, 2f * orbitRadius, 2f * orbitRadius));

        drawGravitationalField(g, planet.pos, planet, zoom);

        g.setColor(Palette.EIGENGRAU);
        g.fill(new Ellipse2D.Float(planet.pos.x - planet.radius, planet.pos.y - planet.radius,
                2f * planet.radius, 2f * planet.radius));
        g.setColor(planet.color);
        g.setStroke(new BasicStroke(2f / zoom));
        g.draw(new Ellipse2D.Float(planet.pos.x - planet.radius, planet.pos.y - planet.radius,
                2f * planet.radius, 2f * planet.radius));
    }

    private void drawStar(Graphics2D g, Star star, float zoom, int starPoints) {
        g.setColor(star.color);
        g.fill(new Ellipse2D.Float(star.pos.x - star.radius, star.pos.y - star.radius,
                2f * star.radius, 2f * star.radius));

        drawGravitationalField(g, star.pos, star, zoom);

        g.translate(star.pos.x, star.pos.y);

        g.rotate(star.anim / 23f * Universe.PI2f);
        Path2D star1 = roundedStar(star.radius + 80f, star.radius + 250f, starPoints, 200f);
        g.setColor(star.color);
        g.setStroke(new BasicStroke(3f / zoom, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(star1);

        g.rotate(-star.anim / 23f * Universe.PI2f);
        g.rotate(star.anim / -19f * Universe.PI2f);
        Path2D star2 = roundedStar(star.radius + 20f, star.radius + 200f, starPoints + 1, 200f);
        g.setStroke(new BasicStroke(3f / zoom, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(star2);

        g.rotate(-star.anim / -19f * Universe.PI2f);
        g.translate(-star.pos.x, -star.pos.y);
    }

    private void drawSpark(Graphics2D g, Spark spark, float zoom) {
        if (spark.fuse.lifetime < 0f) return;
        float life = 1f - spark.fuse.lifetime / spark.ttl;
        Color c = spark.color;
        switch (spark.style) {
            case LINE:
                if (!spark.opos.equals(Vec2.ZERO)) {
                    g.setColor(c);
                    g.setStroke(new BasicStroke(spark.size));
                    g.draw(new java.awt.geom.Line2D.Float(spark.opos.x, spark.opos.y,
                            spark.pos.x, spark.pos.y));
                }
                break;
            case LINE_ABSOLUTE:
                if (!spark.opos.equals(Vec2.ZERO)) {
                    g.setColor(c);
                    g.setStroke(new BasicStroke(spark.size / zoom));
                    g.draw(new java.awt.geom.Line2D.Float(spark.opos.x, spark.opos.y,
                            spark.pos.x, spark.pos.y));
                }
                break;
            case DOT:
                g.setColor(c);
                g.fill(new Ellipse2D.Float(spark.pos.x - spark.size, spark.pos.y - spark.size,
                        2f * spark.size, 2f * spark.size));
                break;
            case DOT_ABSOLUTE:
                g.setColor(c);
                g.fill(new Ellipse2D.Float(spark.pos.x - spark.size / zoom,
                        spark.pos.y - spark.size / zoom,
                        2f * spark.size / zoom, 2f * spark.size / zoom));
                break;
            case RING:
                float alpha = (c.getAlpha() / 255f) * (1f - life);
                g.setColor(new Color(c.getRed() / 255f, c.getGreen() / 255f,
                        c.getBlue() / 255f, alpha));
                float radius = (float) Math.exp(lerp(spark.size, 3f * spark.size, life)) - 1f;
                g.setStroke(new BasicStroke(1f / zoom));
                g.draw(new Ellipse2D.Float(spark.pos.x - radius, spark.pos.y - radius,
                        2f * radius, 2f * radius));
                break;
        }
    }

    private void drawSpacecraft(Graphics2D g, Spacecraft ship, float zoom) {
        g.translate(ship.pos.x, ship.pos.y);
        g.rotate(ship.angle);

        if (ship.landing != null) {
            g.setColor(new Color(0xFFCCCCCC));
            g.setStroke(new BasicStroke(2f / zoom));
            g.draw(legsPath());
        }

        g.setColor(Palette.EIGENGRAU);
        g.fill(shipPath());
        g.setColor(ship.transit ? Color.BLACK : Color.WHITE);
        g.setStroke(new BasicStroke(2f / zoom));
        g.draw(shipPath());

        if (!ship.thrust.equals(Vec2.ZERO)) {
            g.setColor(new Color(0xFFFF8800));
            g.setStroke(new BasicStroke(2f / zoom, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(thrustPath());
        }

        g.rotate(-ship.angle);
        g.translate(-ship.pos.x, -ship.pos.y);

        // trail
        g.setColor(Palette.TRACK);
        g.setStroke(new BasicStroke(1f / zoom));
        Path2D.Float track = new Path2D.Float();
        boolean first = true;
        for (Vec2 p : ship.track.positions) {
            if (first) {
                track.moveTo(p.x, p.y);
                first = false;
            } else {
                track.lineTo(p.x, p.y);
            }
        }
        if (!first) g.draw(track);
    }

    private void drawLanding(Graphics2D g, Landing landing, float zoom) {
        if (!drawFlag) return;
        Vec2 v = landing.planet.pos.add(
                Vec2.makeWithAngleMag(landing.angle, landing.planet.radius));
        float height = 80f;
        g.setColor(Palette.FLAG);
        g.setStroke(new BasicStroke(2f / zoom));
        g.translate(v.x, v.y);
        g.rotate(landing.angle);
        Path2D.Float flag = new Path2D.Float();
        flag.moveTo(0f, 0f);
        flag.lineTo(height, 0f);
        flag.lineTo(height * 0.875f, height * 0.25f);
        flag.lineTo(height * 0.75f, 0f);
        flag.closePath();
        g.draw(flag);
        g.rotate(-landing.angle);
        g.translate(-v.x, -v.y);
    }

    private void drawAutopilot(Graphics2D g, Autopilot autopilot, float zoom) {
        if (autopilot.target == null) return;
        Color color = new Color(0x42, 0x85, 0xF4, 128);
        Planet target = autopilot.target;

        g.setColor(color);
        g.setStroke(new BasicStroke(1f / zoom));
        g.translate(target.pos.x, target.pos.y);
        g.rotate(autopilot.universe.now * Universe.PI2f / 10f);
        float radius = target.radius + autopilot.brakingDistance;
        g.draw(polygon(radius, 15));
        g.rotate(-autopilot.universe.now * Universe.PI2f / 10f);

        float ringRadius = target.radius + autopilot.landingAltitude / 2f;
        g.setColor(new Color(0x42, 0x85, 0xF4, 32));
        g.setStroke(new BasicStroke(autopilot.landingAltitude));
        g.draw(new Ellipse2D.Float(-ringRadius, -ringRadius, 2f * ringRadius, 2f * ringRadius));
        g.translate(-target.pos.x, -target.pos.y);

        g.setColor(color);
        g.setStroke(new BasicStroke(1f / zoom));
        g.draw(new java.awt.geom.Line2D.Float(autopilot.ship.pos.x, autopilot.ship.pos.y,
                autopilot.leadingPos.x, autopilot.leadingPos.y));
        float r = 5f / zoom;
        g.draw(new Ellipse2D.Float(autopilot.leadingPos.x - r, autopilot.leadingPos.y - r,
                2f * r, 2f * r));
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static Path2D.Float polygon(float radius, int sides) {
        Path2D.Float p = new Path2D.Float();
        p.moveTo(radius, 0f);
        float step = Universe.PI2f / sides;
        for (int i = 1; i < sides; i++) {
            p.lineTo(radius * (float) Math.cos(step * i), radius * (float) Math.sin(step * i));
        }
        p.closePath();
        return p;
    }

    private static Path2D.Float roundedStar(float r1, float r2, int points, float corner) {
        int n = points * 2;
        float[] xs = new float[n];
        float[] ys = new float[n];
        float step = Universe.PI2f / (points * 2f);
        for (int i = 0; i < n; i++) {
            float r = (i % 2 == 0) ? r1 : r2;
            xs[i] = r * (float) Math.cos(step * i);
            ys[i] = r * (float) Math.sin(step * i);
        }
        return roundedPolygon(xs, ys, corner);
    }

    private static Path2D.Float roundedPolygon(float[] xs, float[] ys, float corner) {
        int n = xs.length;
        float[] inX = new float[n], inY = new float[n], outX = new float[n], outY = new float[n];
        for (int i = 0; i < n; i++) {
            int p = (i + n - 1) % n;
            int q = (i + 1) % n;
            float pdx = xs[p] - xs[i], pdy = ys[p] - ys[i];
            float ndx = xs[q] - xs[i], ndy = ys[q] - ys[i];
            float pl = (float) Math.hypot(pdx, pdy);
            float nl = (float) Math.hypot(ndx, ndy);
            float d = Math.min(corner, Math.min(pl, nl) * 0.49f);
            inX[i] = xs[i] + pdx / pl * d;
            inY[i] = ys[i] + pdy / pl * d;
            outX[i] = xs[i] + ndx / nl * d;
            outY[i] = ys[i] + ndy / nl * d;
        }
        Path2D.Float path = new Path2D.Float();
        path.moveTo(inX[0], inY[0]);
        path.quadTo(xs[0], ys[0], outX[0], outY[0]);
        for (int i = 1; i < n; i++) {
            path.lineTo(inX[i], inY[i]);
            path.quadTo(xs[i], ys[i], outX[i], outY[i]);
        }
        path.closePath();
        return path;
    }

    private static Path2D.Float shipPath() {
        Path2D.Float p = new Path2D.Float();
        p.moveTo(11.853f, 0f);
        p.curveTo(11.853f, -4.418f, 8.374f, -8f, 4.083f, -8f);
        p.lineTo(-5.5f, -8f);
        p.curveTo(-6.328f, -8f, -7f, -7.328f, -7f, -6.5f);
        p.curveTo(-7f, -5.672f, -6.328f, -5f, -5.5f, -5f);
        p.lineTo(-2.917f, -5f);
        p.curveTo(-1.26f, -5f, 0.083f, -3.657f, 0.083f, -2f);
        p.lineTo(0.083f, 2f);
        p.curveTo(0.083f, 3.657f, -1.26f, 5f, -2.917f, 5f);
        p.lineTo(-5.5f, 5f);
        p.curveTo(-6.328f, 5f, -7f, 5.672f, -7f, 6.5f);
        p.curveTo(-7f, 7.328f, -6.328f, 8f, -5.5f, 8f);
        p.lineTo(4.083f, 8f);
        p.curveTo(8.374f, 8f, 11.853f, 4.418f, 11.853f, 0f);
        p.closePath();
        return p;
    }

    private static Path2D.Float legsPath() {
        Path2D.Float p = new Path2D.Float();
        p.moveTo(-7f, -6.5f); p.lineTo(-10.5f, -6.5f); p.lineTo(-11.5f, -8.5f);
        p.lineTo(-11.5f, -4.5f); p.lineTo(-10.5f, -6.5f); p.closePath();
        p.moveTo(-7f, 6.5f); p.lineTo(-10.5f, 6.5f); p.lineTo(-11.5f, 8.5f);
        p.lineTo(-11.5f, 4.5f); p.lineTo(-10.5f, 6.5f); p.closePath();
        return p;
    }

    private static Path2D.Float thrustPath() {
        Path2D.Float p = new Path2D.Float();
        p.moveTo(-3f - 5f, 0f);
        p.lineTo(1.5f - 5f, -2.5980762f);
        p.lineTo(1.5f - 5f, 2.5980762f);
        p.closePath();
        return p;
    }
}
