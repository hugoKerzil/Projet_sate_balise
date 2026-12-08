package model.data;

public class OceanCurrent extends AbstractData<Integer> {
    private final int speed;
    private final DirectionEnum direction;

    public OceanCurrent(int speed, DirectionEnum direction) {
        this.speed = speed;
        this.direction = direction;
    }

    public int getSpeed() {
        return speed;
    }

    public DirectionEnum getDirection() {
        return direction;
    }

    @Override
    public String getType() {
        return "Courant";
    }

    @Override
    public Integer getValue() {
        return speed;
    }

    @Override
    public String getDetails() {
        String dirLabel = (direction != null) ? direction.toString() : "N/A";
        return speed + " m/s (" + dirLabel + ")";
    }
}
