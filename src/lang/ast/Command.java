package lang.ast;

import lang.SimulationCommandContext;

public sealed interface Command
        permits CreateSatelliteCmd, CreateTrackerCmd, DeleteEntityCmd,
        SetMovementCmd, SetSensorsCmd, StepCmd, SetRunningCmd, CommentCmd {
    void execute(SimulationCommandContext ctx);
}