package lang.ast;

import lang.SimulationCommandContext;

public record CommentCmd(String comment) implements Command {
    @Override
    public void execute(SimulationCommandContext ctx) {
        // Commentaire ignoré à l'exécution
    }
}