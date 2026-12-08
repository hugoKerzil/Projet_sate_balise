package model.data;

public class Temperature extends AbstractData<Double> {
    private final double celsius;

    public Temperature(double celsius) {
        this.celsius = celsius;
    }

    @Override
    public String getType() {
        return "Température";
    }

    @Override
    public Double getValue() {
        return celsius;
    }

    @Override
    public String getDetails() {
        return String.format("%.1f °C", celsius);
    }
}
