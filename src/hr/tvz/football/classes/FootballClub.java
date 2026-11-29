package hr.tvz.football.classes;

import hr.tvz.football.abstracts.Building;
import hr.tvz.football.generics.ClubRegistry;
import hr.tvz.football.helper.ExceptionHandler;
import hr.tvz.football.interfaces.Describable;

import java.time.Year;
import java.util.Objects;

public class FootballClub implements Describable {
    private String name;
    private String city;
    private int establishedYear;
    private Building[] buildings;
    private Coach coach;
    private Player[] players;
    private ClubRegistry<Fan> fans;

    public FootballClub(String name, String city, int establishedYear, Building[] buildings, Coach coach, Player[] players) {
        this(name, city, establishedYear, buildings, coach, players, new ClubRegistry<>());
    }

    public FootballClub(String name, String city, int establishedYear, Building[] buildings,
                        Coach coach, Player[] players, ClubRegistry<Fan> fans) {
        this.name = name;
        this.city = city;
        this.establishedYear = establishedYear;
        this.buildings = buildings;
        this.coach = coach;
        this.players = players;
        this.fans = Objects.requireNonNull(fans, "Evidencija navijača ne smije biti null.");
    }

    public FootballClub() {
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

    public Building[] getBuildings() {
        return buildings;
    }

    public void setBuildings(Building[] buildings) {
        this.buildings = buildings;
    }

    public Coach getCoach() {
        return coach;
    }

    public void setCoach(Coach coach) {
        this.coach = coach;
    }

    public Player[] getPlayers() {
        return players;
    }

    public void setPlayers(Player[] players) {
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

    public static FootballClub[] InsertClubs(int numberOfClubs, ExceptionHandler inputHandler){
        FootballClub[] clubs = new FootballClub[numberOfClubs];
        int currentYear = Year.now().getValue();

        for(int i = 0; i < numberOfClubs; i++){
            System.out.println("===== UNOS KLUBA " + (i+1) + "=====\n");
            var name = inputHandler.insertRequiredText("Naziv kluba: ");
            var city = inputHandler.insertRequiredText("Grad: ");
            var establishedYear = inputHandler.insertWholeNumber(
                    "Godina osnivanja: ", 1, currentYear
            );
            System.out.println("\n");

            var coach = Coach.InsertCoach(inputHandler);

            var numberOfPlayers = inputHandler.insertWholeNumber(
                    "Koliko igrača želite unijeti: ", 0, Integer.MAX_VALUE
            );

            Player[] players = Player.InsertPlayers(inputHandler, numberOfPlayers);

            var numberOfFans = inputHandler.insertWholeNumber(
                    "Koliko navijača želite unijeti: ", 0, Integer.MAX_VALUE
            );
            Fan[] fanArray = Fan.InsertFans(inputHandler, numberOfFans);
            ClubRegistry<Fan> fans = ClubRegistry.fromArray(fanArray);

            var numberOfBuildings = inputHandler.insertWholeNumber(
                    "Koliko građevina želite unijeti: ", 0, Integer.MAX_VALUE
            );

            Building[] buildings = new Building[numberOfBuildings];

            for (int j = 0; j < numberOfBuildings; j++) {
                System.out.println("--- GRAĐEVINA " + (j + 1) + " ---");
                var buildingType = inputHandler.insertListOption(
                        "Vrsta (1 - Stadion, 2 - MedicinskaOrdinacija, 3 - SportskiDom): ",
                        1,
                        3
                );

                switch (buildingType) {
                    case 1:
                        buildings[j] = Stadium.InsertStadium(inputHandler);
                        break;
                    case 2:
                        buildings[j] = MedicalInstitution.InsertMedicalInstitution(inputHandler);
                        break;
                    case 3:
                        buildings[j] = SportsCenter.InsertSportsCenter(inputHandler);
                        break;
                    default:
                        throw new IllegalArgumentException("Nepoznata vrsta građevine: " + buildingType);
                }
            }

            clubs[i] = new FootballClub(name, city, establishedYear, buildings, coach, players, fans);
        }

        return clubs;
    }


    @Override
    public String getDescription() {
        String description = "===== " + name.toUpperCase() + " =====\n"
                + "Grad: " + city + "\n"
                + "Godina osnivanja: " + establishedYear + "\n"
                + "Trener: " + coach.getFullName() + "\n\n"
                + "Igrači:\n";

        for (int i = 0; i < players.length; i++) {
            Player player = players[i];
            description += (i + 1) + ". " + player.getFullName() + ", "
                    + player.getBirthYear() + "., dres " + player.getNumber()
                    + ", " + player.getPosition() + "\n";
        }

        description += "\nNavijači:\n";

        for (int i = 0; i < fans.size(); i++) {
            Fan fan = fans.get(i);
            description += (i + 1) + ". " + fan.getFullName() + ", "
                    + fan.getBirthYear() + "., " + formatMatchesAttended(fan.getMatchesAttended())
                    + ", glasnoća " + fan.getCheeringVolume() + "/10\n";
        }

        description += "\nGrađevine:\n\n";

        for (int i = 0; i < buildings.length; i++) {
            Building building = buildings[i];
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
