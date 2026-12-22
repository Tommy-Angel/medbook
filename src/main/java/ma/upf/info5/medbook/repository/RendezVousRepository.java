package ma.upf.info5.medbook.repository;

import ma.upf.info5.medbook.domain.RendezVous;
import ma.upf.info5.medbook.domain.StatutRendezVous;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface RendezVousRepository extends JpaRepository<RendezVous, Long>, JpaSpecificationExecutor<RendezVous> {

    @Query("""
            select r from RendezVous r
            where r.medecin.id = :medecinId and r.statut = :statut
              and r.dateHeure >= :debut and r.dateHeure < :fin
            order by r.dateHeure
            """)
    List<RendezVous> findDuMedecin(@Param("medecinId") Long medecinId,
                                   @Param("statut") StatutRendezVous statut,
                                   @Param("debut") LocalDateTime debut,
                                   @Param("fin") LocalDateTime fin);

    @Query("""
            select r from RendezVous r
            where r.patient.id = :patientId and r.statut = :statut
              and r.dateHeure >= :debut and r.dateHeure < :fin
            order by r.dateHeure
            """)
    List<RendezVous> findDuPatient(@Param("patientId") Long patientId,
                                   @Param("statut") StatutRendezVous statut,
                                   @Param("debut") LocalDateTime debut,
                                   @Param("fin") LocalDateTime fin);

    @Query("""
            select r from RendezVous r join fetch r.patient
            where r.medecin.id = :medecinId and r.dateHeure >= :debut and r.dateHeure < :fin
            order by r.dateHeure
            """)
    List<RendezVous> planning(@Param("medecinId") Long medecinId,
                              @Param("debut") LocalDateTime debut,
                              @Param("fin") LocalDateTime fin);

    boolean existsByMedecinId(Long medecinId);

    boolean existsByPatientId(Long patientId);

    boolean existsByPatientIdAndStatut(Long patientId, StatutRendezVous statut);
}
