package view;

import java.awt.*;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import model.World;
import model.entity.Tracker;
import nicellipse.component.NiSpace;

public class OceanView extends NiSpace {

    private static final class Bubble {
        final double xRatio;
        int y;
        final int size;

        Bubble(double xRatio, int y, int size) {
            this.xRatio = xRatio;
            this.y = y;
            this.size = size;
        }

        void rise(int oceanHeight) {
            y -= 1;
            if (y < 8) {
                y = Math.max(20, oceanHeight - 10);
            }
        }
    }

    private final List<TrackerView> trackerViews = new ArrayList<>();
    private final List<Bubble> bubbles = new ArrayList<>();

    public OceanView() {
        super("OceanView", new Dimension());
        setLayout(null);
        Random rand = new Random(12);
        for (int i = 0; i < 22; i++) {
            bubbles.add(new Bubble(rand.nextDouble(), 20 + rand.nextInt(300), rand.nextInt(4) + 2));
        }
    }

    public void addTracker(Tracker tracker) {
        TrackerView trackerView = new TrackerView(tracker);
        trackerViews.add(trackerView);
        add(trackerView);
    }

    public List<TrackerView> getTrackerViews() {
        return trackerViews;
    }

    /** Projette la position des balises sur la taille actuelle de l'océan et anime les bulles. */
    public void refresh(World world) {
        int w = getWidth();
        int h = getHeight();

        for (TrackerView tv : trackerViews) {
            tv.refresh(w, h, world);
        }

        for (Bubble b : bubbles) {
            b.rise(h);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        g2.setPaint(new GradientPaint(0, 0, new Color(14, 116, 194), 0, h, new Color(4, 28, 68)));
        g2.fillRect(0, 0, w, h);

        g2.setColor(new Color(140, 220, 255, 18));
        for (int i = 0; i < 5; i++) {
            int topX = (int) (w * (0.12 + i * 0.2));
            Path2D ray = new Path2D.Double();
            ray.moveTo(topX, 0);
            ray.lineTo(topX + 45, 0);
            ray.lineTo(topX + 130, h);
            ray.lineTo(topX - 40, h);
            ray.closePath();
            g2.fill(ray);
        }

        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        for (int i = 1; i <= 3; i++) {
            int y = (h * i) / 4;
            g2.setColor(new Color(180, 225, 255, 35));
            g2.drawLine(0, y, w, y);
            g2.setColor(new Color(200, 235, 255, 120));
            g2.drawString("-" + (i * 100) + " m", w - 52, y - 4);
        }

        g2.setColor(new Color(200, 240, 255, 70));
        for (Bubble b : bubbles) {
            g2.drawOval((int) (b.xRatio * w), b.y % Math.max(1, h), b.size, b.size);
        }

        Path2D wave = new Path2D.Double();
        wave.moveTo(0, 1);
        for (int x = 0; x <= w; x += 20) {
            wave.lineTo(x, 1 + Math.sin(x * 0.04) * 2.0);
        }
        g2.setColor(new Color(175, 238, 255, 220));
        g2.setStroke(new BasicStroke(2.2f));
        g2.draw(wave);

        g2.dispose();
    }

    public void syncWith(List<Tracker> trackers, World world) {
        trackerViews.removeIf(tv -> {
            boolean exists = trackers.contains(tv.getTracker());
            if (!exists) {
                remove(tv);
            }
            return !exists;
        });

        for (Tracker trk : trackers) {
            boolean alreadyShown = trackerViews.stream().anyMatch(tv -> tv.getTracker() == trk);
            if (!alreadyShown) {
                addTracker(trk);
            }
        }
        refresh(world);
    }
}