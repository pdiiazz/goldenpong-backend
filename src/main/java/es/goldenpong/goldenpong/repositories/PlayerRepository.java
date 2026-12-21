package es.goldenpong.goldenpong.repositories;

import es.goldenpong.goldenpong.models.Player;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlayerRepository extends JpaRepository<Player, Integer> {

    List<Player> findByActiveTrue();

    Optional<Player> findByIdAndActiveTrue(Integer id);

    boolean existsByNameIgnoreCaseAndActiveTrue(String name);

    boolean existsByNameIgnoreCaseAndActiveTrueAndIdNot(String name, Integer id);
}
