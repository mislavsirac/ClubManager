package hr.tvz.football.generics;

import hr.tvz.football.abstracts.Person;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.stream.Stream;

public class ClubRegistry<T extends Person> implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final ArrayList<T> elements;

    public ClubRegistry() {
        elements = new ArrayList<>();
    }

    public void add(T element) {
        if (element == null) {
            throw new IllegalArgumentException("Osoba za evidenciju ne smije biti null.");
        }

        elements.add(element);
    }

    public T get(int index) {
        return elements.get(index);
    }

    public int size() {
        return elements.size();
    }

    public boolean isEmpty() {
        return elements.isEmpty();
    }

    public Stream<T> stream() {
        return elements.stream();
    }

    public static <U extends Person> ClubRegistry<U> fromArray(U[] array) {
        if (array == null) {
            throw new IllegalArgumentException("Niz osoba ne smije biti null.");
        }

        ClubRegistry<U> registry = new ClubRegistry<>();
        for (U element : array) {
            registry.add(element);
        }

        return registry;
    }
}
