package model.entity;

import eventHandler.DataTransmissionEvent;
import eventHandler.EventHandler;
import model.activity.Activity;
import model.activity.ExplorationCollection;
import model.data.Data;
import model.data.DirectionEnum;
import model.data.Salinity;
import model.data.Stream;
import model.data.Temperature;
import model.data.Turbidity;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

public class Tracker implements SimulableEntity {
    public static final int DATA_THRESHOLD = 3;
    private static final int TRANSMISSION_VISUAL_TICKS = 25;
    private static final int COLLECT_CHANCE_OUT_OF = 2;

    private String id;
    private int x, y;
    private int vx = 2, vy = 2;
    private int stepsRemaining = 0;
    private List<Data> data = new ArrayList<>();
    private final List<Supplier<Data>> allowedGenerators = new ArrayList<>();
    private Activity activity;
    private boolean waitingAtSurface = false;
    private boolean descendingFromSurface = false;
    private int transmissionTicksRemaining = 0;
    private String activeSatelliteId = null;
    private final Random random = new Random();

    public Tracker(String id, int x, int y) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.activity = new ExplorationCollection();
        initDefaultAllowedData();
        pickNewDirectionLeg();
    }

    private void initDefaultAllowedData() {
        DirectionEnum[] dirs = DirectionEnum.values();
        allowedGenerators.add(() -> new Temperature(12.0 + random.nextDouble() * 10.0));
        allowedGenerators.add(() -> new Salinity(33.0 + random.nextDouble() * 3.0));
        allowedGenerators.add(() -> new Turbidity(random.nextInt(50) + 1));
        if (dirs.length > 0) {
            allowedGenerators.add(() -> new Stream(
                    random.nextInt(5) + 1,
                    dirs[random.nextInt(dirs.length)]
            ));
        }
    }

    public void setAllowedGenerators(List<Supplier<Data>> generators) {
        allowedGenerators.clear();
        if (generators != null && !generators.isEmpty()) {
            allowedGenerators.addAll(generators);
        } else {
            initDefaultAllowedData();
        }
    }

    private void pickNewDirectionLeg() {
        vx = random.nextInt(5) - 2;
        vy = random.nextInt(5) - 2;
        if (vx == 0 && vy == 0) {
            vx = 1;
            vy = 2;
        }
        stepsRemaining = 30 + random.nextInt(40);
    }

    @Override
    public void move(int maxX, int maxY) {
        if (transmissionTicksRemaining > 0) {
            transmissionTicksRemaining--;
            if (transmissionTicksRemaining == 0) {
                data.clear();
                waitingAtSurface = false;
                activeSatelliteId = null;
                descendingFromSurface = true;
                vx = random.nextInt(3) - 1;
                vy = 2;
                stepsRemaining = 25 + random.nextInt(25);
            }
            return;
        }

        if (hasCollectedEnoughData()) {
            descendingFromSurface = false;
            if (y > 0) {
                y = Math.max(0, y - 3);
                waitingAtSurface = (y == 0);
            } else {
                y = 0;
                waitingAtSurface = true;
            }
            return;
        }

        waitingAtSurface = false;

        if (descendingFromSurface) {
            x += vx;
            y += vy;
            if (x <= 0) {
                x = 0;
                vx = Math.abs(vx);
            } else if (x >= maxX) {
                x = maxX;
                vx = -Math.abs(vx);
            }
            int targetDescendY = Math.min(maxY, Math.max(50, maxY / 2));
            if (y >= targetDescendY) {
                y = targetDescendY;
                descendingFromSurface = false;
                pickNewDirectionLeg();
            }
            return;
        }

        if (stepsRemaining <= 0) {
            pickNewDirectionLeg();
        }

        x += vx;
        y += vy;
        stepsRemaining--;

        if (x <= 0) {
            x = 0;
            vx = Math.abs(vx);
        } else if (x >= maxX) {
            x = maxX;
            vx = -Math.abs(vx);
        }

        if (y < 0) {
            y = 0;
            vy = Math.abs(vy);
            if (vy == 0) vy = 1;
        } else if (y >= maxY) {
            y = maxY;
            vy = -Math.abs(vy);
            if (vy == 0) vy = -1;
        }

        if (stepsRemaining <= 0) {
            tryCollectAtEndOfLeg();
            pickNewDirectionLeg();
        }
    }

    private void tryCollectAtEndOfLeg() {
        if (hasCollectedEnoughData() || allowedGenerators.isEmpty()) {
            return;
        }
        if (random.nextInt(COLLECT_CHANCE_OUT_OF) == 0) {
            Supplier<Data> chosen = allowedGenerators.get(random.nextInt(allowedGenerators.size()));
            Data collected = chosen.get();
            data.add(collected);
        }
    }

    public boolean hasCollectedEnoughData() {
        return data.size() >= DATA_THRESHOLD;
    }

    public boolean isWaitingAtSurface() {
        return waitingAtSurface && hasCollectedEnoughData() && transmissionTicksRemaining == 0;
    }

    public boolean isTransmitting() {
        return transmissionTicksRemaining > 0;
    }

    public String getActiveSatelliteId() {
        return activeSatelliteId;
    }

    public void transmitTo(Satellite satellite, EventHandler eventHandler) {
        if (!isWaitingAtSurface() || data.isEmpty()) {
            return;
        }
        if (eventHandler != null) {
            eventHandler.send(new DataTransmissionEvent(this, satellite, data));
        }
        this.activeSatelliteId = satellite.getId();
        this.transmissionTicksRemaining = TRANSMISSION_VISUAL_TICKS;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public int getX() {
        return x;
    }

    public void setX(int x) {
        this.x = x;
    }

    public int getY() {
        return y;
    }

    public void setY(int y) {
        this.y = y;
    }

    public int getVx() {
        return vx;
    }

    public void setVx(int vx) {
        this.vx = vx;
    }

    public int getVy() {
        return vy;
    }

    public void setVy(int vy) {
        this.vy = vy;
    }

    public List<Data> getData() {
        return data;
    }

    public void setData(List<Data> data) {
        this.data = data;
    }

    public Activity getActivity() {
        return activity;
    }

    public void setActivity(Activity activity) {
        this.activity = activity;
    }

    public Random getRandom() {
        return random;
    }

    public void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }
}