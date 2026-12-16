import eventHandler.DataTransmissionEvent;
import lang.CommandParser;
import lang.SimulationCommandContext;
import lang.ast.Program;
import log.SimulationLogger;
import model.Simulation;
import model.World;
import model.entity.Satellite;
import model.entity.Tracker;
import view.CommandBarView;
import view.GlobalView;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class Main {
    private static final int WINDOW_WIDTH = 1000;
    private static final int WINDOW_HEIGHT = 680;
    /** Profondeur logique de l'océan (0 = surface), adaptée à la hauteur de l'OceanView. */
    private static final int OCEAN_DEPTH = 250;
    private static final int TICK_MS = 20;

    public static void main(String[] args) {
        // --- Modèle ---
        Simulation simulation = new Simulation(new World(WINDOW_WIDTH, OCEAN_DEPTH));

        simulation.addSatellite(new Satellite("SAT-1", 280, 45, 2));
        simulation.addSatellite(new Satellite("SAT-2", 430, 95, 3));
        simulation.addSatellite(new Satellite("SAT-3", 550, 145, 2));
        simulation.addSatellite(new Satellite("SAT-4", 390, 205, 1));
        simulation.addSatellite(new Satellite("SAT-5", 760, 50, 2));

        // x = position horizontale du centre, y = profondeur (0 = surface de l'eau)
        simulation.addTracker(new Tracker("TRK-1", 270, 15));
        simulation.addTracker(new Tracker("TRK-2", 100, 100));
        simulation.addTracker(new Tracker("TRK-3", 195, 160));
        simulation.addTracker(new Tracker("TRK-4", 465, 110));
        simulation.addTracker(new Tracker("TRK-5", 125, 210));

        simulation.getEventHandler().registerListener(DataTransmissionEvent.class, new SimulationLogger());

        AtomicBoolean running = new AtomicBoolean(true);

        // --- Vue + horloge ---
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Satellite & Balises");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLayout(new BorderLayout());

            GlobalView globalView = new GlobalView(simulation, WINDOW_WIDTH, WINDOW_HEIGHT);
            SimulationCommandContext ctx = new SimulationCommandContext(simulation, globalView, running);
            CommandParser parser = new CommandParser();

            final CommandBarView[] barHolder = new CommandBarView[1];
            CommandBarView commandBarView = new CommandBarView(rawText -> {
                try {
                    Program program = parser.parseScript(rawText.replace(";", "\n"));
                    program.execute(ctx);
                    barHolder[0].setSuccess(rawText);
                } catch (Exception ex) {
                    barHolder[0].setError(ex.getMessage());
                }
            });
            barHolder[0] = commandBarView;

            frame.add(globalView, BorderLayout.CENTER);
            frame.add(commandBarView, BorderLayout.SOUTH);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);

            new Timer(TICK_MS, e -> {
                if (running.get()) {
                    simulation.tick();
                    globalView.refresh();
                }
            }).start();
        });
    }
}