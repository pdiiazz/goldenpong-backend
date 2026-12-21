package es.goldenpong.goldenpong.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "matches")
public class Match {

    // Default constructor for JPA and Gson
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
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Convert(converter = IsoDateStringConverter.class)
    @Column(name = "match_date", nullable = false)
    private String date;

    @Column(name = "player1_id", nullable = false)
    private Integer player1_id;

    @Column(name = "player2_id", nullable = false)
    private Integer player2_id;

    @Column(name = "points1", nullable = false)
    private Integer points1;

    @Column(name = "points2", nullable = false)
    private Integer points2;

    @Column(name = "active", nullable = false)
    private Boolean active = true;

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
