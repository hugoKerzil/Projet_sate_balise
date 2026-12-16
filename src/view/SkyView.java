package view;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import model.World;
import model.entity.Satellite;
import nicellipse.component.NiSpace;

public class SkyView extends NiSpace {

    private record Star(double xRatio, double yRatio, int size) {}

    private final List<SatelliteView> satelliteViews = new ArrayList<>();
    private final List<Star> stars = new ArrayList<>();

    public SkyView() {
        super("SkyView", new Dimension());
        setLayout(null);
        Random rand = new Random(42);
        for (int i = 0; i < 35; i++) {
            stars.add(new Star(rand.nextDouble(), rand.nextDouble() * 0.78, rand.nextInt(2) + 1));
        }
    }

    public void addSatellite(Satellite satellite) {
        SatelliteView satView = new SatelliteView(satellite);
        satelliteViews.add(satView);
        add(satView);
    }

    public List<SatelliteView> getSatelliteViews() {
        return satelliteViews;
    }

    /** Projette la position des satellites sur la largeur actuelle du ciel. */
    public void refresh(World world) {
        int w = getWidth();
        for (SatelliteView satView : satelliteViews) {
            satView.refresh(w, world);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        // Dégradé espace profond -> bleu horizon
        g2.setPaint(new GradientPaint(0, 0, new Color(13, 27, 48), 0, h, new Color(135, 185, 224)));
        g2.fillRect(0, 0, w, h);

        // Étoiles discrètes en haute altitude
        g2.setColor(new Color(255, 255, 255, 130));
        for (Star s : stars) {
            int sx = (int) (s.xRatio() * w);
            int sy = (int) (s.yRatio() * h);
            if (sy < h - 25) {
                g2.fillOval(sx, sy, s.size(), s.size());
            }
        }

        // Lignes d'orbite en pointillés
        g2.setColor(new Color(255, 255, 255, 30));
        g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 6f}, 0f));
        g2.drawLine(0, (int) (h * 0.25), w, (int) (h * 0.25));
        g2.drawLine(0, (int) (h * 0.55), w, (int) (h * 0.55));

        g2.dispose();
    }

    public void syncWith(List<Satellite> satellites, World world) {
        satelliteViews.removeIf(sv -> {
            boolean exists = satellites.contains(sv.getSatellite());
            if (!exists) {
                remove(sv);
            }
            return !exists;
        });

        for (Satellite sat : satellites) {
            boolean alreadyShown = satelliteViews.stream().anyMatch(sv -> sv.getSatellite() == sat);
            if (!alreadyShown) {
                addSatellite(sat);
            }
        }
        refresh(world);
    }
}