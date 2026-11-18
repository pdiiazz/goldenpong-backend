package es.goldenpong.goldenpong.models;

import com.fasterxml.jackson.annotation.JsonProperty;

public class Match {

    // Default constructor for Gson
    public Match() {
    }

    // Main Constructor
    public Match(String date, Integer player1_id, Integer player2_id, Integer points1, Integer points2) {
        this.date = date;
        this.player1_id = player1_id;
        this.player2_id = player2_id;
        this.points1 = points1;
        this.points2 = points2;
        this.active = true;
    }

    // Class variables
    private Integer id;
    private String date;
    private Integer player1_id;
    private Integer player2_id;
    private Integer points1;
    private Integer points2;
    private Boolean active;

    // Getters
    public Integer getId() {
        return id;
    }

    public String getDate() {
        return date;
    }

    @JsonProperty("player1_id")
    public Integer getPlayer1Id() {
        return player1_id;
    }

    @JsonProperty("player2_id")
    public Integer getPlayer2Id() {
        return player2_id;
    }

    public Integer getPoints1() {
        return points1;
    }

    public Integer getPoints2() {
        return points2;
    }

    public Boolean getActive() {
        return active;
    }

    // Setters
    public void setId(Integer id) {
        this.id = id;
    }

    public void setDate(String date) {
        this.date = date;
    }

    @JsonProperty("player1_id")
    public void setPlayer1Id(Integer player1_id) {
        this.player1_id = player1_id;
    }

    @JsonProperty("player2_id")
    public void setPlayer2Id(Integer player2_id) {
        this.player2_id = player2_id;
    }

    public void setPoints1(Integer points1) {
        this.points1 = points1;
    }

    public void setPoints2(Integer points2) {
        this.points2 = points2;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
