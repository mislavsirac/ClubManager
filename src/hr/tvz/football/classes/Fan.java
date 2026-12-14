package hr.tvz.football.classes;

import hr.tvz.football.abstracts.Person;
import hr.tvz.football.helper.ExceptionHandler;

import java.io.Serial;
import java.time.Year;

public class Fan extends Person {
    @Serial
    private static final long serialVersionUID = 1L;

    private int matchesAttended;
    private int cheeringVolume;

    public Fan(String name, String lastName, int birthYear, int matchesAttended, int cheeringVolume) {
        super(name, lastName, birthYear);
        this.matchesAttended = matchesAttended;
        this.cheeringVolume = cheeringVolume;
    }

    public int getMatchesAttended() {
        return matchesAttended;
    }

    public void setMatchesAttended(int matchesAttended) {
        this.matchesAttended = matchesAttended;
    }

    public int getCheeringVolume() {
        return cheeringVolume;
    }

    public void setCheeringVolume(int cheeringVolume) {
        this.cheeringVolume = cheeringVolume;
    }

    public static Fan InsertFan(ExceptionHandler inputHandler) {
        int currentYear = Year.now().getValue();

        String name = inputHandler.insertRequiredText("Ime: ");
        String lastName = inputHandler.insertRequiredText("Prezime: ");
        int birthYear = inputHandler.insertWholeNumber("Godina rođenja: ", 1, currentYear);
        int matchesAttended = inputHandler.insertWholeNumber(
                "Broj posjećenih utakmica: ", 0, Integer.MAX_VALUE
        );
        int cheeringVolume = inputHandler.insertWholeNumber("Glasnoća navijanja (1-10): ", 1, 10);
        System.out.println();

        return new Fan(name, lastName, birthYear, matchesAttended, cheeringVolume);
    }

    public static Fan[] InsertFans(ExceptionHandler inputHandler, int numberOfFans) {
        Fan[] fans = new Fan[numberOfFans];

        for (int i = 0; i < numberOfFans; i++) {
            System.out.println("--- NAVIJAČ " + (i + 1) + " ---");
            fans[i] = InsertFan(inputHandler);
        }

        return fans;
    }
}
