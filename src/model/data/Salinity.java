package model.data;

public class Salinity implements Data {
    private final double psu;

    public Salinity(double psu) {
        this.psu = psu;
    }

    @Override
    public String getType() {
        return "Salinité";
    }

    @Override
    public Object getValue() {
        return psu;
    }

    @Override
    public String getDetails() {
        return String.format("%.2f PSU", psu);
    }

    @Override
    public String toString() {
        return getType() + " : " + getDetails();
    }
}