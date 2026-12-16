package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Optional;
import model.Simulation;
import model.World;
import model.entity.Satellite;
import model.entity.Tracker;
import nicellipse.component.NiSpace;

/**
 * Vue principale : le ciel en haut, l'océan en bas, et les liens de transmission par-dessus.
 * <p>
 * Elle ne contient aucune règle métier : elle se contente d'afficher l'état de la {@link Simulation}
 * à chaque appel de {@link #refresh()}.
 */
public class GlobalView extends NiSpace {

    private static final double SKY_RATIO = 0.55;

    private final World world;
    private final SkyView skyView;
    private final OceanView oceanView;

    public SkyView getSkyView() {
        return skyView;
    }

    public OceanView getOceanView() {
        return oceanView;
    }

    public GlobalView(Simulation simulation, int width, int height) {
        super("Global", new Dimension(width, height));
        setLayout(null);
        setPreferredSize(new Dimension(width, height));
        setSize(width, height);

        this.world = simulation.getWorld();
        this.skyView = new SkyView();
        this.oceanView = new OceanView();

        add(skyView);
        add(oceanView);
        doLayout();

        for (Satellite satellite : simulation.getSatellites()) {
            skyView.addSatellite(satellite);
        }
        for (Tracker tracker : simulation.getTrackers()) {
            oceanView.addTracker(tracker);
        }
    }

    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        int skyHeight = (int) (h * SKY_RATIO);
        skyView.setBounds(0, 0, w, skyHeight);
        oceanView.setBounds(0, skyHeight, w, h - skyHeight);
    }

    /** Met à jour l'affichage à partir de l'état courant du modèle. */
    public void refresh() {
        skyView.refresh(world);
        oceanView.refresh(world);
        repaint();
    }

    @Override
    protected void paintChildren(Graphics g) {
        super.paintChildren(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int oceanOffsetY = oceanView.getY();
        for (TrackerView tv : oceanView.getTrackerViews()) {
            Optional<Satellite> linked = tv.getTracker().getLinkedSatellite();
            if (linked.isPresent()) {
                int tx = tv.getX() + tv.getWidth() / 2;
                int ty = oceanOffsetY + tv.getY() + 6;
                for (SatelliteView sv : skyView.getSatelliteViews()) {
                    if (sv.getSatellite() == linked.get()) {
                        int sx = sv.getX() + sv.getWidth() / 2;
                        int sy = sv.getY() + sv.getHeight() / 2;
                        g2.setColor(new Color(110, 245, 255, 210));
                        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[]{6f, 5f}, 0f));
                        g2.drawLine(tx, ty, sx, sy);
                        break;
                    }
                }
            }
        }
        g2.dispose();
    }
}
