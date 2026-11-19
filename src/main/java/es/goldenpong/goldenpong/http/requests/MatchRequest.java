package es.goldenpong.goldenpong.http.requests;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public class MatchRequest {
    // Class variables
    @NotBlank
    @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}", message = "La fecha debe tener el formato yyyy-MM-dd")
    private String date;

    @NotNull
    @JsonProperty("player1_id")
    private Integer player1Id;

    @NotNull
    @JsonProperty("player2_id")
    private Integer player2Id;

    @NotNull
    @Min(0)
    private Integer points1;

    @NotNull
    @Min(0)
    private Integer points2;

    // Getters
    public String getDate() {
        return date;
    }

    public Integer getPlayer1Id() {
        return player1Id;
    }

    public Integer getPlayer2Id() {
        return player2Id;
    }

    public Integer getPoints1() {
        return points1;
    }

    public Integer getPoints2() {
        return points2;
    }

    // Setters
    public void setDate(String date) {
        this.date = date;
    }

    public void setPlayer1Id(Integer player1Id) {
        this.player1Id = player1Id;
    }

    public void setPlayer2Id(Integer player2Id) {
        this.player2Id = player2Id;
    }

    public void setPoints1(Integer points1) {
        this.points1 = points1;
    }

    public void setPoints2(Integer points2) {
        this.points2 = points2;
    }
}
