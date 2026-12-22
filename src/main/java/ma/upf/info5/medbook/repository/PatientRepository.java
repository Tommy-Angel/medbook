package ma.upf.info5.medbook.repository;

import ma.upf.info5.medbook.domain.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PatientRepository extends JpaRepository<Patient, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByCinIgnoreCase(String cin);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByCinIgnoreCaseAndIdNot(String cin, Long id);

    @Query("""
            select p from Patient p
            where (:q is null
                   or lower(p.nom) like lower(concat('%', cast(:q as string), '%'))
                   or lower(p.prenom) like lower(concat('%', cast(:q as string), '%'))
                   or lower(p.cin) = lower(cast(:q as string)))
            order by p.nom, p.prenom
            """)
    List<Patient> rechercher(@Param("q") String q);
}
