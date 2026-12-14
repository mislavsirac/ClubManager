package hr.tvz.football.files;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;
import hr.tvz.football.abstracts.Building;
import hr.tvz.football.classes.Coach;
import hr.tvz.football.classes.Fan;
import hr.tvz.football.classes.FootballClub;
import hr.tvz.football.classes.MedicalInstitution;
import hr.tvz.football.classes.Player;
import hr.tvz.football.classes.SportsCenter;
import hr.tvz.football.classes.Stadium;
import hr.tvz.football.enums.Position;
import hr.tvz.football.records.Address;

import java.io.IOException;
import java.io.InvalidObjectException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;
import static java.nio.file.StandardOpenOption.APPEND;
import static java.nio.file.StandardOpenOption.CREATE;

public class FileService {
    private static final Path CLUBS_FILE = Path.of("podaci", "klubovi.txt");
    private static final Path MEMBERS_FILE = Path.of("podaci", "clanovi.json");
    private static final Path OUTPUT_FILE = Path.of("ispis.txt");
    private static final Path ERRORS_FILE = Path.of("errors.txt");
    private static final Path STATE_FILE = Path.of("klubovi.ser");

    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss");
    private static final ObjectInputFilter STATE_FILTER = ObjectInputFilter.Config.createFilter(
            "java.base/java.util.HashMap;java.base/java.util.ArrayList;java.base/java.util.Map$Entry;"
                    + "java.base/java.lang.Object;java.base/java.lang.String;java.base/java.lang.Integer;"
                    + "java.base/java.lang.Number;java.base/java.lang.Boolean;java.base/java.lang.Enum;"
                    + "hr.tvz.football.abstracts.*;hr.tvz.football.classes.*;hr.tvz.football.records.Address;"
                    + "hr.tvz.football.enums.Position;hr.tvz.football.generics.ClubRegistry;!*"
    );

    private final Gson gson = new GsonBuilder().setStrictness(Strictness.STRICT).create();

    public void resetOutput() throws IOException {
        Files.writeString(OUTPUT_FILE, "", UTF_8);
        try {
            Files.writeString(ERRORS_FILE, "", UTF_8, CREATE, APPEND);
        } catch (IOException e) {
            reportLogFailure(e);
        }
    }

    public void printLine(String text) {
        String line = text + System.lineSeparator();
        System.out.print(line);
        try (var writer = Files.newBufferedWriter(OUTPUT_FILE, UTF_8, CREATE, APPEND)) {
            writer.write(line);
        } catch (IOException e) {
            logError("Zapisivanje u " + OUTPUT_FILE, e, true);
            System.err.println("Nije moguće zapisati ispis u " + OUTPUT_FILE + ".");
        }
    }

    public Map<String, FootballClub> loadClubs() throws IOException {
        Map<String, FootballClub> clubs = new HashMap<>();
        int currentYear = Year.now().getValue();
        boolean buildingsStarted = false;

        try (var reader = Files.newBufferedReader(CLUBS_FILE, UTF_8)) {
            int lineNumber = 0;
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (lineNumber == 1 && line.startsWith("\uFEFF")) {
                    line = line.substring(1);
                }
                String record = line.trim();
                if (record.isEmpty() || record.startsWith("#")) {
                    continue;
                }

                String[] fields = record.split(";", -1);
                String type = fields[0].trim();
                try {
                    switch (type) {
                        case "KLUB" -> {
                            if (buildingsStarted) {
                                throw new IllegalArgumentException("Zapis KLUB mora biti prije zapisa građevina.");
                            }
                            addClub(clubs, fields, currentYear);
                        }
                        case "STADION", "MEDICINSKA_ORDINACIJA", "SPORTSKI_DOM" -> {
                            buildingsStarted = true;
                            addBuilding(clubs, fields, type, currentYear);
                        }
                        default -> throw new IllegalArgumentException("Nepoznata oznaka zapisa: '" + type + "'.");
                    }
                } catch (IllegalArgumentException e) {
                    reportInputError(CLUBS_FILE + ", redak " + lineNumber, e);
                }
            }
        }

        if (clubs.isEmpty()) {
            throw new IOException("Datoteka " + CLUBS_FILE + " ne sadrži valjane klubove.");
        }
        return clubs;
    }

    private static void addClub(Map<String, FootballClub> clubs, String[] fields, int currentYear) {
        requireFieldCount(fields, 8);
        String name = requireText(fields[1], "naziv kluba");
        String key = FootballClub.normalizeClubName(name);
        if (clubs.containsKey(key)) {
            throw new IllegalArgumentException("Klub '" + name + "' već je učitan.");
        }

        String city = requireText(fields[2], "grad kluba");
        int establishedYear = parseNumber(fields[3], "godina osnivanja", 1, currentYear);
        Coach coach = new Coach(
                requireText(fields[4], "ime trenera"),
                requireText(fields[5], "prezime trenera"),
                parseNumber(fields[6], "godina rođenja trenera", 1, currentYear),
                parseNumber(fields[7], "godine iskustva trenera", 0, Integer.MAX_VALUE)
        );
        clubs.put(key, new FootballClub(name, city, establishedYear, new ArrayList<>(), coach, new ArrayList<>()));
    }

    private static void addBuilding(Map<String, FootballClub> clubs, String[] fields, String type, int currentYear) {
        requireFieldCount(fields, type.equals("STADION") ? 9 : 8);
        FootballClub club = findClub(clubs, fields[1]);
        String name = requireText(fields[2], "naziv građevine");
        Address address = new Address(
                requireText(fields[3], "ulica"),
                requireText(fields[4], "kućni broj"),
                requireText(fields[5], "grad građevine")
        );
        Building building = switch (type) {
            case "STADION" -> new Stadium(address, name,
                    parseOptionalNumber(fields[6], "kapacitet stadiona", 1, Integer.MAX_VALUE),
                    parseOptionalNumber(fields[7], "godina izgradnje stadiona", 1, currentYear),
                    fields[8].isBlank() ? null : parseBoolean(fields[8], "natkrivenost stadiona"));
            case "MEDICINSKA_ORDINACIJA" -> new MedicalInstitution(address, name,
                    parseNumber(fields[6], "broj ambulanti", 1, Integer.MAX_VALUE),
                    parseBoolean(fields[7], "hitna služba"));
            case "SPORTSKI_DOM" -> new SportsCenter(address, name,
                    parseNumber(fields[6], "broj kreveta", 1, Integer.MAX_VALUE),
                    parseBoolean(fields[7], "blagovaonica"));
            default -> throw new IllegalArgumentException("Nepoznata vrsta građevine: '" + type + "'.");
        };
        club.getBuildings().add(building);
    }

    public void loadMembers(Map<String, FootballClub> clubs) {
        JsonArray members;
        try (var reader = Files.newBufferedReader(MEMBERS_FILE, UTF_8)) {
            JsonElement document = gson.fromJson(reader, JsonElement.class);
            if (!(document instanceof JsonArray array)) {
                throw new JsonParseException("Očekivano je JSON polje zapisa članova.");
            }
            members = array;
        } catch (IOException | JsonParseException e) {
            reportInputError(MEMBERS_FILE.toString(), e);
            return;
        }

        int currentYear = Year.now().getValue();
        for (int index = 0; index < members.size(); index++) {
            try {
                JsonElement entry = members.get(index);
                if (!(entry instanceof JsonObject record)) {
                    throw new JsonParseException("Očekivan je JSON objekt člana.");
                }
                validateJsonFields(record);
                ClubMemberDto member = gson.fromJson(record, ClubMemberDto.class);
                addMember(clubs, member, currentYear);
            } catch (IllegalArgumentException | JsonParseException e) {
                reportInputError(MEMBERS_FILE + ", zapis " + (index + 1), e);
            }
        }
    }

    private static void validateJsonFields(JsonObject record) {
        for (String field : new String[]{"klub", "vrsta", "ime", "prezime", "pozicija"}) {
            JsonElement value = record.get(field);
            if (value != null && !value.isJsonNull()
                    && (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString())) {
                throw new JsonParseException("Polje '" + field + "' mora biti tekst.");
            }
        }
        for (String field : new String[]{"godinaRodjenja", "brojDresa", "brojPosjecenihUtakmica", "glasnocaNavijanja"}) {
            JsonElement value = record.get(field);
            if (value == null || value.isJsonNull()) {
                continue;
            }
            if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
                throw new JsonParseException("Polje '" + field + "' mora biti cijeli broj.");
            }
            try {
                value.getAsBigDecimal().intValueExact();
            } catch (ArithmeticException | NumberFormatException e) {
                throw new JsonParseException("Neispravan cijeli broj u polju '" + field + "': " + value, e);
            }
        }
    }

    private static void addMember(Map<String, FootballClub> clubs, ClubMemberDto member, int currentYear) {
        FootballClub club = findClub(clubs, member.getClub());
        String type = requireText(member.getType(), "vrsta člana");
        String name = requireText(member.getName(), "ime člana");
        String lastName = requireText(member.getLastName(), "prezime člana");
        int birthYear = requireNumber(member.getBirthYear(), "godina rođenja člana", 1, currentYear);

        switch (type) {
            case "IGRAC" -> club.getPlayers().add(new Player(name, lastName, birthYear,
                    requireNumber(member.getJerseyNumber(), "broj dresa", 1, 99),
                    Position.valueOf(requireText(member.getPosition(), "pozicija igrača"))));
            case "NAVIJAC" -> club.getFans().add(new Fan(name, lastName, birthYear,
                    requireNumber(member.getMatchesAttended(), "broj posjećenih utakmica", 0, Integer.MAX_VALUE),
                    requireNumber(member.getCheeringVolume(), "glasnoća navijanja", 1, 10)));
            default -> throw new IllegalArgumentException("Nepoznata vrsta člana: '" + type + "'.");
        }
    }

    public void saveState(Map<String, FootballClub> clubs) throws IOException {
        Path directory = STATE_FILE.toAbsolutePath().getParent();
        Path temporaryFile = Files.createTempFile(directory, "klubovi-", ".tmp");
        try {
            try (var stream = Files.newOutputStream(temporaryFile);
                 var output = new ObjectOutputStream(stream)) {
                output.writeObject(new HashMap<>(clubs));
            }
            try {
                Files.move(temporaryFile, STATE_FILE, REPLACE_EXISTING, ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporaryFile, STATE_FILE, REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    public Map<String, FootballClub> loadState() throws IOException, ClassNotFoundException {
        try (var stream = Files.newInputStream(STATE_FILE);
             var input = new ObjectInputStream(stream)) {
            input.setObjectInputFilter(STATE_FILTER);
            if (!(input.readObject() instanceof Map<?, ?> savedClubs)) {
                throw new InvalidObjectException("Spremljeno stanje nije mapa klubova.");
            }

            Map<String, FootballClub> clubs = new HashMap<>();
            for (var entry : savedClubs.entrySet()) {
                if (!(entry.getKey() instanceof String key)
                        || !(entry.getValue() instanceof FootballClub club)
                        || club.getName() == null
                        || !key.equals(FootballClub.normalizeClubName(club.getName()))
                        || club.getCoach() == null
                        || club.getPlayers() == null || club.getBuildings() == null || club.getFans() == null) {
                    throw new InvalidObjectException("Spremljeno stanje sadrži neispravan zapis kluba.");
                }
                clubs.put(key, club);
            }
            return clubs;
        }
    }

    public void logError(String location, Throwable error, boolean includeStackTrace) {
        try (var writer = Files.newBufferedWriter(ERRORS_FILE, UTF_8, CREATE, APPEND)) {
            writer.write(TIMESTAMP.format(LocalDateTime.now()) + " | " + location + " | "
                    + error.getClass().getSimpleName() + " | " + errorMessage(error));
            writer.newLine();
            if (includeStackTrace) {
                StringWriter trace = new StringWriter();
                error.printStackTrace(new PrintWriter(trace));
                writer.write(trace.toString());
            }
        } catch (IOException e) {
            reportLogFailure(e);
        }
    }

    private void reportInputError(String location, Exception error) {
        logError(location, error, false);
        System.err.println("Pogreška (" + location + "): " + errorMessage(error));
    }

    private static void reportLogFailure(IOException error) {
        System.err.println("Nije moguće zapisati u " + ERRORS_FILE + ": " + errorMessage(error));
    }

    private static String errorMessage(Throwable error) {
        return error.getMessage() == null ? "Poruka pogreške nije dostupna." : error.getMessage();
    }

    private static FootballClub findClub(Map<String, FootballClub> clubs, String name) {
        String clubName = requireText(name, "naziv kluba");
        FootballClub club = clubs.get(FootballClub.normalizeClubName(clubName));
        if (club == null) {
            throw new IllegalArgumentException("Klub '" + clubName + "' nije učitan.");
        }
        return club;
    }

    private static void requireFieldCount(String[] fields, int expected) {
        if (fields.length != expected) {
            throw new IllegalArgumentException("Očekivano " + expected + " polja, pronađeno " + fields.length + ".");
        }
    }

    private static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Obvezno polje '" + field + "' je prazno.");
        }
        return value.trim();
    }

    private static int requireNumber(Integer value, String field, int minimum, int maximum) {
        if (value == null) {
            throw new IllegalArgumentException("Nedostaje cijeli broj u polju '" + field + "'.");
        }
        if (value < minimum || value > maximum) {
            throw new IllegalArgumentException("Vrijednost polja '" + field + "' mora biti između "
                    + minimum + " i " + maximum + ": " + value);
        }
        return value;
    }

    private static int parseNumber(String text, String field, int minimum, int maximum) {
        int number;
        try {
            number = Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new NumberFormatException("Neispravan cijeli broj u polju '" + field + "': '" + text.trim() + "'.");
        }
        return requireNumber(number, field, minimum, maximum);
    }

    private static Integer parseOptionalNumber(String text, String field, int minimum, int maximum) {
        return text.isBlank() ? null : parseNumber(text, field, minimum, maximum);
    }

    private static boolean parseBoolean(String text, String field) {
        String value = text.trim();
        if (value.equalsIgnoreCase("true")) {
            return true;
        }
        if (value.equalsIgnoreCase("false")) {
            return false;
        }
        throw new IllegalArgumentException("Polje '" + field + "' mora biti true ili false: '" + value + "'.");
    }
}
