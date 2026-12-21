CREATE TABLE players (
    id INT NOT NULL AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    games_won INT NOT NULL DEFAULT 0,
    games_lost INT NOT NULL DEFAULT 0,
    total_points INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
);

CREATE INDEX idx_players_active_name ON players (active, name);

CREATE TABLE matches (
    id INT NOT NULL AUTO_INCREMENT,
    match_date DATE NOT NULL,
    player1_id INT NOT NULL,
    player2_id INT NOT NULL,
    points1 INT NOT NULL,
    points2 INT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT fk_matches_player1 FOREIGN KEY (player1_id) REFERENCES players (id),
    CONSTRAINT fk_matches_player2 FOREIGN KEY (player2_id) REFERENCES players (id)
);
