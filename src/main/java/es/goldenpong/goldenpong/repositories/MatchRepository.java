package es.goldenpong.goldenpong.repositories;

import es.goldenpong.goldenpong.models.Match;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MatchRepository extends JpaRepository<Match, Integer> {

    List<Match> findByActiveTrue();

    Optional<Match> findByIdAndActiveTrue(Integer id);
}
