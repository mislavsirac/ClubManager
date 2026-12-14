package hr.tvz.football.app;

import hr.tvz.football.abstracts.Person;
import hr.tvz.football.classes.FootballClub;
import hr.tvz.football.exceptions.ClubNotFoundException;
import hr.tvz.football.files.FileService;
import hr.tvz.football.generics.ClubRegistry;
import hr.tvz.football.helper.ExceptionHandler;

import java.io.IOException;
import java.util.HashSet;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;
import java.util.StringJoiner;

public class Main {
    public static void main(String[] args) {
        var scanner = new Scanner(System.in);
        var files = new FileService();
        boolean outputReady = false;

        try {
            var inputHandler = new ExceptionHandler(scanner);
            try {
                files.resetOutput();
                outputReady = true;
            } catch (IOException e) {
                files.logError("Priprema ispisa (ispis.txt)", e, true);
                System.err.println("Nije moguće pripremiti ispis.txt.");
                return;
            }

            files.printLine("Učitavanje podataka iz datoteka...");
            Map<String, FootballClub> clubsByName;
            try {
                clubsByName = files.loadClubs();
            } catch (IOException e) {
                files.logError("Učitavanje podaci/klubovi.txt", e, true);
                System.err.println("Nije moguće učitati osnovne podatke iz podaci/klubovi.txt.");
                return;
            }
            files.loadMembers(clubsByName);
            PrintLoadSummary(files, clubsByName);

            NavigationMenu(inputHandler, files, clubsByName);
        } catch (RuntimeException e) {
            files.logError("Izvođenje programa", e, true);
            System.err.println("Program je prekinut zbog neočekivane pogreške.");
        } finally {
            scanner.close();
            if (outputReady) {
                files.printLine("Program je završio.");
            } else {
                System.out.println("Program je završio.");
            }
        }
    }

    private static void PrintLoadSummary(FileService files, Map<String, FootballClub> clubsByName) {
        long playerCount = clubsByName.values().stream().mapToLong(club -> club.getPlayers().size()).sum();
        long fanCount = clubsByName.values().stream().mapToLong(club -> club.getFans().size()).sum();
        long buildingCount = clubsByName.values().stream().mapToLong(club -> club.getBuildings().size()).sum();

        files.printLine("Učitano klubova: " + clubsByName.size()
                + "\nUčitano igrača: " + playerCount
                + "\nUčitano navijača: " + fanCount
                + "\nUčitano građevina: " + buildingCount);
    }

    private static void NavigationMenu(ExceptionHandler inputHandler, FileService files,
                                       Map<String, FootballClub> clubsByName) {
        int selection = 1;

        while (selection != 0){

            files.printLine("""

                    ===== NOGOMETNI KLUBOVI =====
                    1 - Pretraži klub
                    2 - Ispiši gradove klubova
                    3 - Ispiši sve klubove
                    4 - Spremi stanje u datoteku
                    5 - Učitaj spremljeno stanje
                    0 - Završi program""");
            selection = inputHandler.insertListOption("Odabir: ", 0, 5);

            switch (selection) {
                case 1 -> ClubSearch(inputHandler, files, clubsByName);
                case 2 -> PrintClubCities(files, clubsByName);
                case 3 -> PrintAllClubs(files, clubsByName);
                case 4 -> {
                    try {
                        files.saveState(clubsByName);
                        files.printLine("Stanje je spremljeno u klubovi.ser.");
                    } catch (IOException e) {
                        files.logError("Spremanje klubovi.ser", e, true);
                        System.err.println("Spremanje stanja nije uspjelo.");
                    }
                }
                case 5 -> {
                    try {
                        clubsByName = files.loadState();
                        files.printLine("Stanje je učitano iz klubovi.ser."
                                + "\nBroj učitanih klubova: " + clubsByName.size());
                    } catch (IOException | ClassNotFoundException e) {
                        files.logError("Učitavanje klubovi.ser", e, true);
                        System.err.println("Učitavanje spremljenog stanja nije uspjelo.");
                    }
                }
            }
        }
    }

    private static void ClubSearch(ExceptionHandler inputHandler, FileService files,
                                   Map<String, FootballClub> clubsByName) {
        var searchString = inputHandler.insertRequiredText("\nUnesite naziv kluba: ");

        try {
            var match = FindClub(clubsByName, searchString);
            files.printLine("\n" + match.getDescription());
            PrintFanCount(files, match.getFans());
            PrintFanNames(files, match.getFans());
        } catch (ClubNotFoundException e) {
            files.printLine(e.getMessage());
        }
    }

    private static FootballClub FindClub(Map<String, FootballClub> clubsByName, String name)
            throws ClubNotFoundException {
        FootballClub club = clubsByName.get(FootballClub.normalizeClubName(name));
        if (club == null) {
            throw new ClubNotFoundException(name);
        }

        return club;
    }

    private static void PrintClubCities(FileService files, Map<String, FootballClub> clubsByName) {
        Set<String> cities = new HashSet<>();
        clubsByName.values().forEach(club -> cities.add(club.getCity()));

        var output = new StringJoiner("\n").add("\nGradovi klubova:");
        if (cities.isEmpty()) {
            output.add("Nema unesenih gradova.");
        }
        cities.forEach(city -> output.add(city));
        files.printLine(output.toString());
    }

    private static void PrintAllClubs(FileService files, Map<String, FootballClub> clubsByName) {
        var output = new StringJoiner("\n").add("\nPopis nogometnih klubova:");
        clubsByName.forEach((key, club) -> output.add(club.getName() + " - " + club.getCity()));
        files.printLine(output.toString());
    }

    private static void PrintFanCount(FileService files, ClubRegistry<?> registry) {
        files.printLine("Broj navijača: " + registry.size());
    }

    private static void PrintFanNames(FileService files, ClubRegistry<? extends Person> registry) {
        var output = new StringJoiner("\n").add("Popis imena navijača:");

        if (registry.isEmpty()) {
            output.add("Nema unesenih osoba.");
        }

        for (int i = 0; i < registry.size(); i++) {
            Person person = registry.get(i);
            output.add(person.getFullName());
        }
        files.printLine(output.toString());
    }
}
