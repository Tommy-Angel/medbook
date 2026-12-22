package ma.upf.info5.medbook.repository;

import ma.upf.info5.medbook.domain.Specialite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpecialiteRepository extends JpaRepository<Specialite, Long> {

    Optional<Specialite> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);
}
