package model.data;

public class Turbidity extends AbstractData<Integer> {
    private final int ntu;

    public Turbidity(int ntu) {
        this.ntu = ntu;
    }

    @Override
    public String getType() {
        return "Turbidité";
    }

    @Override
    public Integer getValue() {
        return ntu;
    }

    @Override
    public String getDetails() {
        return ntu + " NTU";
    }
}
