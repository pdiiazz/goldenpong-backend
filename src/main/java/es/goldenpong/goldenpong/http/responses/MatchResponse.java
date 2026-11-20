package es.goldenpong.goldenpong.http.responses;

public class MatchResponse {
    // Class variables
    private Integer id;
    private String date;
    private Integer player1_id;
    private Integer player2_id;
    private Integer points1;
    private Integer points2;
    private Boolean active;

    // Constructors
    public MatchResponse() {
    }

    public MatchResponse(Integer id, String date, Integer player1_id, Integer player2_id,
                         Integer points1, Integer points2, Boolean active) {
        this.id = id;
        this.date = date;
        this.player1_id = player1_id;
        this.player2_id = player2_id;
        this.points1 = points1;
        this.points2 = points2;
        this.active = active;
    }

    // Getters
    public Integer getId() {
        return id;
    }

    public String getDate() {
        return date;
    }

    public Integer getPlayer1_id() {
        return player1_id;
    }

    public Integer getPlayer2_id() {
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

    public void setPlayer1_id(Integer player1_id) {
        this.player1_id = player1_id;
    }

    public void setPlayer2_id(Integer player2_id) {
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
