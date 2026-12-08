package model.data;

public class Salinity extends AbstractData<Double> {
    private final double psu;

    public Salinity(double psu) {
        this.psu = psu;
    }

    @Override
    public String getType() {
        return "Salinité";
    }

    @Override
    public Double getValue() {
        return psu;
    }

    @Override
    public String getDetails() {
        return String.format("%.2f PSU", psu);
    }
}
