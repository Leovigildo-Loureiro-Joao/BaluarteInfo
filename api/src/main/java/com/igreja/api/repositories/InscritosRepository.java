package com.igreja.api.repositories;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.igreja.api.models.ActividadeModel;
import com.igreja.api.models.InscritosModel;
import com.igreja.api.models.UserModel;
import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;


public interface InscritosRepository extends JpaRepository<InscritosModel, Long> {
    List<InscritosModel> findByActividade(ActividadeModel actividade);
     @Query(
        value = """
            SELECT
               *
            FROM InscritosModel as inscr
            WHERE inscr.actividade_id = :act_id
            and inscr.user_id = :user_id
        """
    )
    Optional<InscritosModel> findByActividadeUserId(@Param("act_id") long act_id,@Param("user_id") long user_id)
    long countByActividade(ActividadeModel actividade);
    long countByDataInscricaoBetween(LocalDateTime start, LocalDateTime end);
    Page<InscritosModel> findByActividade(ActividadeModel actividade, Pageable pageable);
    Page<InscritosModel> findByUser(UserModel user, Pageable pageable);
    Page<InscritosModel> findAll(Pageable pageable);
    
}
