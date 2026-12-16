package view;

import javax.swing.*;
import java.awt.*;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Barre de saisie de commandes permettant de piloter la simulation en direct.
 */
public class CommandBarView extends JPanel {

    private final JTextField inputField;
    private final JButton runButton;
    private final JLabel statusLabel;
    private final Consumer<String> onCommandSubmitted;

    public CommandBarView(Consumer<String> onCommandSubmitted) {
        super(new BorderLayout(8, 4));
        this.onCommandSubmitted = Objects.requireNonNull(onCommandSubmitted);

        setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

        this.inputField = new JTextField();
        this.inputField.setToolTipText(
                "Ex: satellite SAT-6 500 80 3 ; balise TRK-6 300 100 ; mouvement TRK-1 fixe ; supprimer SAT-2 ; pause ; avancer 20"
        );

        this.runButton = new JButton("Exécuter");
        this.statusLabel = new JLabel("Prêt");

        JPanel topRow = new JPanel(new BorderLayout(8, 0));
        topRow.add(new JLabel("Commande :"), BorderLayout.WEST);
        topRow.add(inputField, BorderLayout.CENTER);
        topRow.add(runButton, BorderLayout.EAST);

        add(topRow, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        inputField.addActionListener(e -> submit());
        runButton.addActionListener(e -> submit());
    }

    private void submit() {
        String raw = inputField.getText().trim();
        if (raw.isEmpty()) {
            return;
        }
        try {
            onCommandSubmitted.accept(raw);
            setSuccess(raw);
        } catch (Exception ex) {
            String message = ex.getMessage();
            setError((message == null || message.isBlank()) ? ex.getClass().getSimpleName() : message);
        }
    }

    public void setSuccess(String commandText) {
        statusLabel.setForeground(new Color(20, 120, 45));
        statusLabel.setText("OK : " + commandText);
        inputField.setText("");
    }

    public void setError(String message) {
        statusLabel.setForeground(new Color(175, 30, 30));
        statusLabel.setText("Erreur : " + message);
    }
}