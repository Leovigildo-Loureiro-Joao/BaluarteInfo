package com.igreja.api.repositories;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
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
    @Query("""
    SELECT inscr
    FROM InscritosModel inscr
    WHERE inscr.actividade.id = :act_id
      AND inscr.user.id = :user_id
    """)
    Optional<InscritosModel> findByActividadeUserId(@Param("act_id") long act_id,@Param("user_id") long user_id);
    long countByActividade(ActividadeModel actividade);
    long countByDataInscricaoBetween(LocalDateTime start, LocalDateTime end);
    @EntityGraph(attributePaths = {"user", "actividade"})
    Page<InscritosModel> findByActividade(ActividadeModel actividade, Pageable pageable);
    @EntityGraph(attributePaths = {"user", "actividade"})
    Page<InscritosModel> findByUser(UserModel user, Pageable pageable);
    @EntityGraph(attributePaths = {"user", "actividade"})
    Page<InscritosModel> findAll(Pageable pageable);
    
}
