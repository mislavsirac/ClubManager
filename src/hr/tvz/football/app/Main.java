package hr.tvz.football.app;

import hr.tvz.football.abstracts.Person;
import hr.tvz.football.classes.FootballClub;
import hr.tvz.football.exceptions.ClubNotFoundException;
import hr.tvz.football.generics.ClubRegistry;
import hr.tvz.football.helper.ExceptionHandler;

import java.util.HashSet;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;

public class Main {
    public static void main(String[] args) {
        var scanner = new Scanner(System.in);

        try {
            var inputHandler = new ExceptionHandler(scanner);
            var numberOfClubs = inputHandler.insertWholeNumber(
                    "Koliko klubova želite unijeti: ", 1, Integer.MAX_VALUE
            );

            var clubsByName = FootballClub.InsertClubs(numberOfClubs, inputHandler);

            NavigationMenu(inputHandler, clubsByName);
        } finally {
            scanner.close();
            System.out.println("Program je završio.");
        }
    }

    private static void NavigationMenu(ExceptionHandler inputHandler, Map<String, FootballClub> clubsByName){
        int selection = 1;

        while (selection != 0){

            System.out.println("===== NOGOMETNI KLUBOVI =====\n");
            System.out.println("1 - Pretraži klub");
            System.out.println("2 - Ispiši gradove klubova");
            System.out.println("3 - Ispiši sve klubove");
            System.out.println("0 - Završi program");
            selection = inputHandler.insertListOption("Odabir: ", 0, 3);

            switch (selection) {
                case 1 -> ClubSearch(inputHandler, clubsByName);
                case 2 -> PrintClubCities(clubsByName);
                case 3 -> PrintAllClubs(clubsByName);
            }
        }
    }

    private static void ClubSearch(ExceptionHandler inputHandler, Map<String, FootballClub> clubsByName){
        var searchString = inputHandler.insertRequiredText("\nUnesite naziv kluba: ");

        try {
            var match = FindClub(clubsByName, searchString);
            System.out.println(match.getDescription());
            System.out.println();
            PrintFanCount(match.getFans());
            PrintFanNames(match.getFans());
            System.out.println();
        } catch (ClubNotFoundException e) {
            System.out.println(e.getMessage());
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

    private static void PrintClubCities(Map<String, FootballClub> clubsByName) {
        Set<String> cities = new HashSet<>();
        clubsByName.values().forEach(club -> cities.add(club.getCity()));

        System.out.println("\nGradovi klubova:");
        if (cities.isEmpty()) {
            System.out.println("Nema unesenih gradova.");
        }
        cities.forEach(city -> System.out.println(city));
        System.out.println();
    }

    private static void PrintAllClubs(Map<String, FootballClub> clubsByName) {
        System.out.println("\nPopis nogometnih klubova:");
        clubsByName.forEach((key, club) -> System.out.println(club.getName() + " - " + club.getCity()));
        System.out.println();
    }

    private static void PrintFanCount(ClubRegistry<?> registry) {
        System.out.println("Broj navijača: " + registry.size());
    }

    private static void PrintFanNames(ClubRegistry<? extends Person> registry) {
        System.out.println("Popis imena navijača:");

        if (registry.isEmpty()) {
            System.out.println("Nema unesenih osoba.");
            return;
        }

        for (int i = 0; i < registry.size(); i++) {
            Person person = registry.get(i);
            System.out.println(person.getFullName());
        }
    }
}
