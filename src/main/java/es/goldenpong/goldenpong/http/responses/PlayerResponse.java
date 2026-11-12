package es.goldenpong.goldenpong.http.responses;

public class PlayerResponse {
    // Class variables
    private Integer id;
    private String name;
    private Integer games_won;
    private Integer games_lost;
    private Integer total_points;

    // Constructors
    public PlayerResponse() {
    }

    public PlayerResponse(Integer id, String name, Integer games_won, Integer games_lost, Integer total_points) {
        this.id = id;
        this.name = name;
        this.games_won = games_won;
        this.games_lost = games_lost;
        this.total_points = total_points;
    }

    // Getters
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getGames_won() {
        return games_won;
    }

    public void setGames_won(Integer games_won) {
        this.games_won = games_won;
    }

    public Integer getGames_lost() {
        return games_lost;
    }

    public void setGames_lost(Integer games_lost) {
        this.games_lost = games_lost;
    }

    public Integer getTotal_points() {
        return total_points;
    }

    public void setTotal_points(Integer total_points) {
        this.total_points = total_points;
    }
}
