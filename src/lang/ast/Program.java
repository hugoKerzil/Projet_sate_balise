package lang.ast;

import lang.SimulationCommandContext;
import java.util.List;

public record Program(List<Command> commands) {
    public void execute(SimulationCommandContext ctx) {
        for (Command command : commands) {
            command.execute(ctx);
        }
    }
}