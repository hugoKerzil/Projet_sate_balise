package lang;

import lang.ast.Command;
import lang.ast.CommentCmd;
import lang.ast.CreateSatelliteCmd;
import lang.ast.CreateTrackerCmd;
import lang.ast.DeleteEntityCmd;
import lang.ast.Program;
import lang.ast.SetMovementCmd;
import lang.ast.SetRunningCmd;
import lang.ast.SetSensorsCmd;
import lang.ast.StepCmd;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

public class CommandParser {
    public static final int MAX_STEP_TICKS = 10_000;

    private static final Set<String> KNOWN_SENSORS = Set.of(
            "temperature", "temp",
            "salinite", "salinity",
            "turbidite", "turbidity",
            "courant", "courantometre", "oceancurrent"
    );

    public Program parseScript(String script) {
        if (script == null) {
            throw new IllegalArgumentException("Le script ne peut pas être null");
        }

        List<Command> commands = new ArrayList<>();
        String[] lines = script.split("\\R");

        for (int i = 0; i < lines.length; i++) {
            int lineNumber = i + 1;
            String trimmed = lines[i].trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (isComment(trimmed)) {
                commands.add(new CommentCmd(trimmed));
                continue;
            }

            String[] rawStatements = trimmed.split(";");
            for (int j = 0; j < rawStatements.length; j++) {
                String statement = rawStatements[j].trim();
                if (statement.isEmpty()) {
                    continue;
                }
                if (isComment(statement)) {
                    String rest = String.join(";", Arrays.copyOfRange(rawStatements, j, rawStatements.length)).trim();
                    commands.add(new CommentCmd(rest));
                    break;
                }
                commands.add(parseStatement(statement, lineNumber));
            }
        }
        return new Program(commands);
    }

    public Program parseFile(Path path) throws IOException {
        return parseScript(Files.readString(path));
    }

    private boolean isComment(String text) {
        return text.startsWith("#") || text.startsWith("//");
    }

    private Command parseStatement(String line, int lineNumber) {
        String[] parts = line.split("\\s+");
        String keyword = parts[0].toLowerCase();

        return switch (keyword) {
            case "satellite" -> {
                if (parts.length != 5) {
                    throw new IllegalArgumentException("Ligne " + lineNumber + " : usage -> satellite <id> <x> <y> <vitesse>");
                }
                yield new CreateSatelliteCmd(
                        parts[1],
                        parseInt(parts[2], "x", lineNumber),
                        parseInt(parts[3], "y", lineNumber),
                        parsePositiveInt(parts[4], "vitesse", lineNumber)
                );
            }
            case "balise", "tracker" -> {
                if (parts.length != 4) {
                    throw new IllegalArgumentException("Ligne " + lineNumber + " : usage -> balise <id> <x> <y>");
                }
                yield new CreateTrackerCmd(
                        parts[1],
                        parseInt(parts[2], "x", lineNumber),
                        parseInt(parts[3], "y", lineNumber)
                );
            }
            case "supprimer", "delete" -> {
                if (parts.length != 2) {
                    throw new IllegalArgumentException("Ligne " + lineNumber + " : usage -> supprimer <id>");
                }
                yield new DeleteEntityCmd(parts[1]);
            }
            case "mouvement", "movement" -> parseMovement(parts, lineNumber);
            case "capteurs", "sensors" -> parseSensors(parts, lineNumber);
            case "avancer", "step" -> {
                if (parts.length != 2) {
                    throw new IllegalArgumentException("Ligne " + lineNumber + " : usage -> avancer <nbTicks>");
                }
                yield new StepCmd(parseIntInRange(parts[1], "nbTicks", 1, MAX_STEP_TICKS, lineNumber));
            }
            case "pause" -> {
                if (parts.length != 1) {
                    throw new IllegalArgumentException("Ligne " + lineNumber + " : usage -> pause");
                }
                yield new SetRunningCmd(false);
            }
            case "reprendre", "play", "run" -> {
                if (parts.length != 1) {
                    throw new IllegalArgumentException("Ligne " + lineNumber + " : usage -> reprendre");
                }
                yield new SetRunningCmd(true);
            }
            default -> throw new IllegalArgumentException("Ligne " + lineNumber + " : commande inconnue '" + parts[0] + "'");
        };
    }

    private SetMovementCmd parseMovement(String[] parts, int lineNumber) {
        if (parts.length < 3 || parts.length > 4) {
            throw new IllegalArgumentException("Ligne " + lineNumber + " : usage -> mouvement <id> <type> [vitesse]");
        }
        String entityId = parts[1];
        String type = parts[2].toLowerCase();

        return switch (type) {
            case "fixe", "stationary", "derive", "drift", "descente", "descent", "auto", "normal", "cycle" -> {
                if (parts.length != 3) {
                    throw new IllegalArgumentException(
                            "Ligne " + lineNumber + " : le mouvement '" + parts[2] + "' ne prend pas de paramètre (usage -> mouvement <id> " + parts[2] + ")"
                    );
                }
                yield new SetMovementCmd(entityId, type, null);
            }
            case "orbit", "horizontal", "montee", "ascent", "vertical" -> {
                if (parts.length != 4) {
                    throw new IllegalArgumentException(
                            "Ligne " + lineNumber + " : usage -> mouvement <id> " + parts[2] + " <vitesse>"
                    );
                }
                yield new SetMovementCmd(entityId, type, parsePositiveInt(parts[3], "vitesse", lineNumber));
            }
            default -> throw new IllegalArgumentException(
                    "Ligne " + lineNumber + " : type de mouvement inconnu '" + parts[2] + "' (attendu : fixe, orbit, montee, descente, derive, auto)"
            );
        };
    }

    private SetSensorsCmd parseSensors(String[] parts, int lineNumber) {
        if (parts.length < 3) {
            throw new IllegalArgumentException("Ligne " + lineNumber + " : usage -> capteurs <trackerId> <capteur1> [capteur2...]");
        }
        List<String> sensors = List.of(Arrays.copyOfRange(parts, 2, parts.length));
        for (String name : sensors) {
            String lower = name.toLowerCase();
            if (lower.equals("default") || lower.equals("all")) {
                if (sensors.size() > 1) {
                    throw new IllegalArgumentException(
                            "Ligne " + lineNumber + " : '" + name + "' doit être utilisé seul dans capteurs"
                    );
                }
            } else if (!KNOWN_SENSORS.contains(lower)) {
                throw new IllegalArgumentException(
                        "Ligne " + lineNumber + " : capteur inconnu '" + name + "' (attendu : temperature, salinite, turbidite, courant, all)"
                );
            }
        }
        return new SetSensorsCmd(parts[1], sensors);
    }

    private int parseInt(String token, String fieldName, int lineNumber) {
        try {
            return Integer.parseInt(token);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Ligne " + lineNumber + " : " + fieldName + " invalide '" + token + "' (entier attendu)"
            );
        }
    }

    private int parsePositiveInt(String token, String fieldName, int lineNumber) {
        int value = parseInt(token, fieldName, lineNumber);
        if (value < 1) {
            throw new IllegalArgumentException(
                    "Ligne " + lineNumber + " : " + fieldName + " doit être >= 1 (reçu : " + value + ")"
            );
        }
        return value;
    }

    private int parseIntInRange(String token, String fieldName, int min, int max, int lineNumber) {
        int value = parseInt(token, fieldName, lineNumber);
        if (value < min || value > max) {
            throw new IllegalArgumentException(
                    "Ligne " + lineNumber + " : " + fieldName + " doit être compris entre " + min + " et " + max + " (reçu : " + value + ")"
            );
        }
        return value;
    }
}
