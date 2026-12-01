package com.igreja.api.repositories;

import java.util.Optional;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.igreja.api.models.ComentarioLikeModel;
import com.igreja.api.models.ComentarioModel;
import com.igreja.api.models.UserModel;
import java.time.LocalDateTime;

public interface ComentarioLikeRepository extends JpaRepository<ComentarioLikeModel, Long> {

    Optional<ComentarioLikeModel> findByComentarioAndUser(ComentarioModel comentario, UserModel user);

    long countByComentario(ComentarioModel comentario);

    @Query("""
            select new com.igreja.api.repositories.ComentarioCount(l.comentario.id, count(l))
            from ComentarioLikeModel l
            where l.comentario.id in :comentarioIds
            group by l.comentario.id
            """)
    List<ComentarioCount> countByComentarioIds(@Param("comentarioIds") Collection<Integer> comentarioIds);

    long countByDataLikeBetween(LocalDateTime start, LocalDateTime end);

    void deleteByComentarioAndUser(ComentarioModel comentario, UserModel user);
}
