package model.data;

public class Turbidity implements Data {
    private final int value;

    public Turbidity(int value) {
        this.value = value;
    }

    public int getValueInt() {
        return value;
    }

    @Override
    public String getType() {
        return "Turbidité";
    }

    @Override
    public Object getValue() {
        return value;
    }

    @Override
    public String getDetails() {
        return value + " NTU";
    }

    @Override
    public String toString() {
        return getType() + " : " + getDetails();
    }
}