package model.data;

/**
 * Base commune des mesures : factorise la représentation textuelle {@link #toString()}.
 */
public abstract class AbstractData<T> implements Data<T> {

    @Override
    public String toString() {
        return getType() + " : " + getDetails();
    }
}
