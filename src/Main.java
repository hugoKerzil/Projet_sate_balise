import eventHandler.DataTransmissionEvent;
import java.awt.BorderLayout;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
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
import view.LogView;

public class Main {
    private static final int WINDOW_WIDTH = 1000;
    private static final int SIMULATION_HEIGHT = 620;
    private static final int LOG_HEIGHT = 150;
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

            GlobalView globalView = new GlobalView(simulation, WINDOW_WIDTH, SIMULATION_HEIGHT);
            LogView logView = new LogView(WINDOW_WIDTH, LOG_HEIGHT);
            simulation.getEventHandler().registerListener(DataTransmissionEvent.class, logView);

            SimulationCommandContext ctx = new SimulationCommandContext(simulation, running);
            CommandParser parser = new CommandParser();

            CommandBarView commandBarView = new CommandBarView(rawText -> {
                Program program = parser.parseScript(rawText);
                try {
                    program.execute(ctx);
                } finally {
                    globalView.refresh();
                }
            });

            JPanel root = new JPanel(new BorderLayout());
            root.add(commandBarView, BorderLayout.NORTH);
            root.add(globalView, BorderLayout.CENTER);
            root.add(logView, BorderLayout.SOUTH);

            frame.setContentPane(root);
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