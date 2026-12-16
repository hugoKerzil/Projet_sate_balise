package view;

import eventHandler.DataTransmissionEvent;
import eventHandler.TransmissionEventListener;
import log.SimulationLogger;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Panneau d'affichage en direct des logs de transmission.
 * S'abonne directement au bus d'événements de la simulation via {@link TransmissionEventListener}.
 */
public class LogView extends JPanel implements TransmissionEventListener {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final Color BG_HEADER = new Color(11, 21, 38);
    private static final Color BG_LOG = new Color(7, 15, 29);
    private static final Color FG_TEXT = new Color(215, 232, 248);
    private static final Color FG_MUTED = new Color(130, 175, 215);
    private static final Color BORDER_COLOR = new Color(36, 68, 108);

    private final JTextArea textArea;
    private final JLabel counterLabel;
    private int transmissionCount = 0;

    public LogView(int width, int height) {
        super(new BorderLayout());
        setPreferredSize(new Dimension(width, height));
        setBackground(BG_LOG);
        setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));

        // En-tête : titre + compteur + bouton Effacer
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(BG_HEADER);
        header.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

        JLabel title = new JLabel("Journal des transmissions");
        title.setForeground(FG_TEXT);
        title.setFont(new Font("SansSerif", Font.BOLD, 12));

        counterLabel = new JLabel("0 transmission");
        counterLabel.setForeground(FG_MUTED);
        counterLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));

        JButton clearButton = new JButton("Effacer");
        clearButton.setFocusPainted(false);
        clearButton.addActionListener(e -> clear());

        JPanel rightControls = new JPanel(new BorderLayout(10, 0));
        rightControls.setOpaque(false);
        rightControls.add(counterLabel, BorderLayout.WEST);
        rightControls.add(clearButton, BorderLayout.EAST);

        header.add(title, BorderLayout.WEST);
        header.add(rightControls, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // Zone de texte défilante
        textArea = new JTextArea();
        textArea.setEditable(false);
        textArea.setBackground(BG_LOG);
        textArea.setForeground(FG_TEXT);
        textArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        textArea.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(BG_LOG);
        add(scrollPane, BorderLayout.CENTER);
    }

    @Override
    public void onDataTransmission(DataTransmissionEvent event) {
        String line = "[" + LocalTime.now().format(TIME_FORMAT) + "] "
                + SimulationLogger.formatTransmission(event) + "\n";

        Runnable appendTask = () -> {
            textArea.append(line);
            textArea.setCaretPosition(textArea.getDocument().getLength());
            transmissionCount++;
            counterLabel.setText(transmissionCount + (transmissionCount > 1 ? " transmissions" : " transmission"));
        };

        if (SwingUtilities.isEventDispatchThread()) {
            appendTask.run();
        } else {
            SwingUtilities.invokeLater(appendTask);
        }
    }

    public void clear() {
        textArea.setText("");
        transmissionCount = 0;
        counterLabel.setText("0 transmission");
    }
}
