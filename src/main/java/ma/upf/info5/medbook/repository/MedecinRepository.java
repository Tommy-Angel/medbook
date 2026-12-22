package ma.upf.info5.medbook.repository;

import ma.upf.info5.medbook.domain.Medecin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MedecinRepository extends JpaRepository<Medecin, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    long countBySpecialiteId(Long specialiteId);

    @Query("""
            select m from Medecin m join fetch m.specialite s
            where (:nom is null or lower(m.nom) like lower(concat('%', cast(:nom as string), '%')))
              and (:specialite is null or upper(s.code) = upper(cast(:specialite as string)))
            order by m.nom, m.prenom
            """)
    List<Medecin> rechercher(@Param("nom") String nom, @Param("specialite") String specialite);
}
