package hr.tvz.football.files;

import com.google.gson.annotations.SerializedName;

public class ClubMemberDto {
    @SerializedName("klub")
    private String club;
    @SerializedName("vrsta")
    private String type;
    @SerializedName("ime")
    private String name;
    @SerializedName("prezime")
    private String lastName;
    @SerializedName("godinaRodjenja")
    private Integer birthYear;
    @SerializedName("brojDresa")
    private Integer jerseyNumber;
    @SerializedName("pozicija")
    private String position;
    @SerializedName("brojPosjecenihUtakmica")
    private Integer matchesAttended;
    @SerializedName("glasnocaNavijanja")
    private Integer cheeringVolume;

    public ClubMemberDto() {
    }

    public String getClub() {
        return club;
    }

    public void setClub(String club) {
        this.club = club;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public Integer getBirthYear() {
        return birthYear;
    }

    public void setBirthYear(Integer birthYear) {
        this.birthYear = birthYear;
    }

    public Integer getJerseyNumber() {
        return jerseyNumber;
    }

    public void setJerseyNumber(Integer jerseyNumber) {
        this.jerseyNumber = jerseyNumber;
    }

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public Integer getMatchesAttended() {
        return matchesAttended;
    }

    public void setMatchesAttended(Integer matchesAttended) {
        this.matchesAttended = matchesAttended;
    }

    public Integer getCheeringVolume() {
        return cheeringVolume;
    }

    public void setCheeringVolume(Integer cheeringVolume) {
        this.cheeringVolume = cheeringVolume;
    }
}
