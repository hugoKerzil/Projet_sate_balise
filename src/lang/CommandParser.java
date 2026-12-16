package lang;

import lang.ast.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CommandParser {

    public Program parseScript(String script) {
        List<Command> commands = new ArrayList<>();
        String[] lines = script.split("\\R");

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) {
                continue;
            }
            if (line.startsWith("#") || line.startsWith("//")) {
                commands.add(new CommentCmd(line));
                continue;
            }
            commands.add(parseLine(line, i + 1));
        }
        return new Program(commands);
    }

    public Program parseFile(Path path) throws IOException {
        return parseScript(Files.readString(path));
    }

    private Command parseLine(String line, int lineNumber) {
        String[] parts = line.split("\\s+");
        String keyword = parts[0].toLowerCase();

        return switch (keyword) {
            case "satellite" -> {
                if (parts.length != 5) {
                    throw new IllegalArgumentException("Ligne " + lineNumber + " : usage -> satellite <id> <x> <y> <vitesse>");
                }
                yield new CreateSatelliteCmd(
                        parts[1],
                        Integer.parseInt(parts[2]),
                        Integer.parseInt(parts[3]),
                        Integer.parseInt(parts[4])
                );
            }
            case "balise", "tracker" -> {
                if (parts.length != 4) {
                    throw new IllegalArgumentException("Ligne " + lineNumber + " : usage -> balise <id> <x> <y>");
                }
                yield new CreateTrackerCmd(
                        parts[1],
                        Integer.parseInt(parts[2]),
                        Integer.parseInt(parts[3])
                );
            }
            case "supprimer", "delete" -> {
                if (parts.length != 2) {
                    throw new IllegalArgumentException("Ligne " + lineNumber + " : usage -> supprimer <id>");
                }
                yield new DeleteEntityCmd(parts[1]);
            }
            case "mouvement", "movement" -> {
                if (parts.length != 4) {
                    throw new IllegalArgumentException("Ligne " + lineNumber + " : usage -> mouvement <id> <type> <param>");
                }
                yield new SetMovementCmd(parts[1], parts[2], Integer.parseInt(parts[3]));
            }
            case "capteurs", "sensors" -> {
                if (parts.length < 3) {
                    throw new IllegalArgumentException("Ligne " + lineNumber + " : usage -> capteurs <trackerId> <capteur1> [capteur2...]");
                }
                List<String> sensors = Arrays.asList(Arrays.copyOfRange(parts, 2, parts.length));
                yield new SetSensorsCmd(parts[1], sensors);
            }
            case "avancer", "step" -> {
                if (parts.length != 2) {
                    throw new IllegalArgumentException("Ligne " + lineNumber + " : usage -> avancer <nbTicks>");
                }
                yield new StepCmd(Integer.parseInt(parts[1]));
            }
            case "pause" -> new SetRunningCmd(false);
            case "reprendre", "play", "run" -> new SetRunningCmd(true);
            default -> throw new IllegalArgumentException("Ligne " + lineNumber + " : commande inconnue '" + parts[0] + "'");
        };
    }
}