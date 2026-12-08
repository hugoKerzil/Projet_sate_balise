package model.data;

public class Stream implements Data {
    private final int vitesse;
    private final DirectionEnum direction;

    public Stream(int vitesse, DirectionEnum direction) {
        this.vitesse = vitesse;
        this.direction = direction;
    }

    public int getVitesse() {
        return vitesse;
    }

    public DirectionEnum getDirection() {
        return direction;
    }

    @Override
    public String getType() {
        return "Courant";
    }

    @Override
    public Object getValue() {
        return vitesse;
    }

    @Override
    public String getDetails() {
        String dirLabel = (direction != null) ? direction.toString() : "N/A";
        return vitesse + " m/s (" + dirLabel + ")";
    }

    @Override
    public String toString() {
        return getType() + " : " + getDetails();
    }
}