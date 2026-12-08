package model.data;

public class Temperature implements Data {
    private final double celsius;

    public Temperature(double celsius) {
        this.celsius = celsius;
    }

    @Override
    public String getType() {
        return "Température";
    }

    @Override
    public Object getValue() {
        return celsius;
    }

    @Override
    public String getDetails() {
        return String.format("%.1f °C", celsius);
    }

    @Override
    public String toString() {
        return getType() + " : " + getDetails();
    }
}