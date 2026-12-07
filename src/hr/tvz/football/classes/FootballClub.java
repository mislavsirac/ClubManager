package hr.tvz.football.classes;

import hr.tvz.football.abstracts.Building;
import hr.tvz.football.enums.Position;
import hr.tvz.football.generics.ClubRegistry;
import hr.tvz.football.helper.ExceptionHandler;
import hr.tvz.football.interfaces.Describable;

import java.time.Year;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class FootballClub implements Describable {
    private String name;
    private String city;
    private int establishedYear;
    private List<Building> buildings;
    private Coach coach;
    private List<Player> players;
    private ClubRegistry<Fan> fans;

    public FootballClub(String name, String city, int establishedYear, List<Building> buildings,
                        Coach coach, List<Player> players) {
        this(name, city, establishedYear, buildings, coach, players, new ClubRegistry<>());
    }

    public FootballClub(String name, String city, int establishedYear, List<Building> buildings,
                        Coach coach, List<Player> players, ClubRegistry<Fan> fans) {
        this.name = name;
        this.city = city;
        this.establishedYear = establishedYear;
        this.buildings = buildings;
        this.coach = coach;
        this.players = players;
        this.fans = Objects.requireNonNull(fans, "Evidencija navijača ne smije biti null.");
    }

    public FootballClub() {
        buildings = new ArrayList<>();
        players = new ArrayList<>();
        fans = new ClubRegistry<>();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public int getEstablishedYear() {
        return establishedYear;
    }

    public void setEstablishedYear(int establishedYear) {
        this.establishedYear = establishedYear;
    }

    public List<Building> getBuildings() {
        return buildings;
    }

    public void setBuildings(List<Building> buildings) {
        this.buildings = buildings;
    }

    public Coach getCoach() {
        return coach;
    }

    public void setCoach(Coach coach) {
        this.coach = coach;
    }

    public List<Player> getPlayers() {
        return players;
    }

    public void setPlayers(List<Player> players) {
        this.players = players;
    }

    public ClubRegistry<Fan> getFans() {
        return fans;
    }

    public void setFans(ClubRegistry<Fan> fans) {
        this.fans = Objects.requireNonNull(fans, "Evidencija navijača ne smije biti null.");
    }

    public int getTotalNumberOfBeds() {
        int totalNumberOfBeds = 0;

        for (Building building : buildings) {
            if (building instanceof SportsCenter sportsCenter) {
                totalNumberOfBeds += sportsCenter.getNumberOfBeds();
            }
        }

        return totalNumberOfBeds;
    }

    public long getNumberOfAttackers() {
        return players.stream()
                .filter(player -> player.getPosition() == Position.NAPADAC)
                .count();
    }

    public static String normalizeClubName(String name) {
        // Match the simple Unicode case folding used by String.equalsIgnoreCase.
        int[] codePoints = name.codePoints()
                .map(codePoint -> Character.toLowerCase(Character.toUpperCase(codePoint)))
                .toArray();
        return new String(codePoints, 0, codePoints.length);
    }

    public static Map<String, FootballClub> InsertClubs(int numberOfClubs, ExceptionHandler inputHandler){
        Map<String, FootballClub> clubsByName = new HashMap<>();
        int currentYear = Year.now().getValue();

        for(int i = 0; i < numberOfClubs; i++){
            System.out.println("===== UNOS KLUBA " + (i+1) + "=====\n");
            var name = inputHandler.insertRequiredText("Naziv kluba: ");
            var clubKey = normalizeClubName(name);
            while (clubsByName.containsKey(clubKey)) {
                System.out.println("Pogreška: klub s tim nazivom već postoji.");
                name = inputHandler.insertRequiredText("Naziv kluba: ");
                clubKey = normalizeClubName(name);
            }
            var city = inputHandler.insertRequiredText("Grad: ");
            var establishedYear = inputHandler.insertWholeNumber(
                    "Godina osnivanja: ", 1, currentYear
            );
            System.out.println("\n");

            var coach = Coach.InsertCoach(inputHandler);

            var numberOfPlayers = inputHandler.insertWholeNumber(
                    "Koliko igrača želite unijeti: ", 0, Integer.MAX_VALUE
            );

            List<Player> players = new ArrayList<>(Arrays.asList(Player.InsertPlayers(inputHandler, numberOfPlayers)));

            var numberOfFans = inputHandler.insertWholeNumber(
                    "Koliko navijača želite unijeti: ", 0, Integer.MAX_VALUE
            );
            Fan[] fanArray = Fan.InsertFans(inputHandler, numberOfFans);
            ClubRegistry<Fan> fans = ClubRegistry.fromArray(fanArray);

            var numberOfBuildings = inputHandler.insertWholeNumber(
                    "Koliko građevina želite unijeti: ", 0, Integer.MAX_VALUE
            );

            List<Building> buildings = new ArrayList<>();

            for (int j = 0; j < numberOfBuildings; j++) {
                System.out.println("--- GRAĐEVINA " + (j + 1) + " ---");
                var buildingType = inputHandler.insertListOption(
                        "Vrsta (1 - Stadion, 2 - MedicinskaOrdinacija, 3 - SportskiDom): ",
                        1,
                        3
                );

                buildings.add(switch (buildingType) {
                    case 1 -> Stadium.InsertStadium(inputHandler);
                    case 2 -> MedicalInstitution.InsertMedicalInstitution(inputHandler);
                    case 3 -> SportsCenter.InsertSportsCenter(inputHandler);
                    default -> throw new IllegalArgumentException("Nepoznata vrsta građevine: " + buildingType);
                });
            }

            clubsByName.put(clubKey, new FootballClub(name, city, establishedYear, buildings, coach, players, fans));
        }

        return clubsByName;
    }


    @Override
    public String getDescription() {
        String description = "===== " + name.toUpperCase() + " =====\n"
                + "Grad: " + city + "\n"
                + "Godina osnivanja: " + establishedYear + "\n"
                + "Trener: " + coach.getFullName() + "\n\n"
                + "Igrači:\n";

        List<String> playerLines = new ArrayList<>();
        players.stream()
                .sorted((first, second) -> Integer.compare(first.getNumber(), second.getNumber()))
                .forEach(player -> playerLines.add((playerLines.size() + 1) + ". " + player.getFullName() + ", "
                        + player.getBirthYear() + "., dres " + player.getNumber()
                        + ", " + player.getPosition() + "\n"));

        description += String.join("", playerLines);
        description += "Broj napadača: " + getNumberOfAttackers() + "\n";
        description += "\nNavijači:\n";

        List<String> fanLines = new ArrayList<>();
        fans.stream()
                .sorted((first, second) -> Integer.compare(second.getMatchesAttended(), first.getMatchesAttended()))
                .forEach(fan -> fanLines.add((fanLines.size() + 1) + ". " + fan.getFullName() + ", "
                        + fan.getBirthYear() + "., " + formatMatchesAttended(fan.getMatchesAttended())
                        + ", glasnoća " + fan.getCheeringVolume() + "/10\n"));

        description += String.join("", fanLines);
        description += "\nGrađevine:\n\n";

        for (int i = 0; i < buildings.size(); i++) {
            Building building = buildings.get(i);
            if (building == null) {
                continue;
            }

            String buildingCapacity = building.getBuildingCapacity();
            description += building.getBuildingDescription(i + 1, buildingCapacity) + "\n\n";
        }

        description += "Ukupan broj kreveta: " + getTotalNumberOfBeds();
        return description;
    }

    private static String formatMatchesAttended(int count) {
        int lastDigit = count % 10;
        int lastTwoDigits = count % 100;

        if (lastTwoDigits < 11 || lastTwoDigits > 14) {
            if (lastDigit == 1) {
                return count + " posjećena utakmica";
            }
            if (lastDigit >= 2 && lastDigit <= 4) {
                return count + " posjećene utakmice";
            }
        }

        return count + " posjećenih utakmica";
    }
}
