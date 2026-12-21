package es.goldenpong.goldenpong.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "players")
public class Player {

    // Default constructor for JPA and Gson
    public Player() {
    }

    // Main Constructor
    public Player(String name, String password_hash) {
        this.name = name;
        this.password_hash = password_hash;
        this.active = true;
    }

    // Class variables
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "name", nullable = false, length = 50)
    private String name;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String password_hash;

    @Column(name = "active", nullable = false)
    private Boolean active = true;

    @Column(name = "games_won", nullable = false)
    private Integer games_won = 0;

    @Column(name = "games_lost", nullable = false)
    private Integer games_lost = 0;

    @Column(name = "total_points", nullable = false)
    private Integer total_points = 0;

    // Getters
    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Boolean getActive() {
        return active;
    }

    // Setters
    public void setId(Integer id) {
        this.id = id;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    // @JsonProperty keeps the same field name as in users.json
    @JsonProperty("password_hash")
    public String getPasswordHash() {
        return password_hash;
    }

    @JsonProperty("password_hash")
    public void setPasswordHash(String password_hash) {
        this.password_hash = password_hash;
    }

    @JsonProperty("games_won")
    public int getGamesWon() {
        return games_won;
    }

    @JsonProperty("games_won")
    public void setGamesWon(int games_won) {
        this.games_won = games_won;
    }

    @JsonProperty("games_lost")
    public int getGamesLost() {
        return games_lost;
    }

    @JsonProperty("games_lost")
    public void setGamesLost(int games_lost) {
        this.games_lost = games_lost;
    }

    @JsonProperty("total_points")
    public int getTotalPoints() {
        return total_points;
    }

    @JsonProperty("total_points")
    public void setTotalPoints(int total_points) {
        this.total_points = total_points;
    }
}
