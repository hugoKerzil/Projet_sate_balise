package model.data;

/**
 * Mesure océanographique typée et immuable.
 *
 * @param <T> type de la valeur mesurée
 */
public interface Data<T> {
    String getType();
    T getValue();
    String getDetails();
}
