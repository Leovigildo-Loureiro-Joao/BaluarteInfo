package com.igreja.api.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.igreja.api.models.SessionModel;

import jakarta.persistence.LockModeType;

public interface SessionRepository extends JpaRepository<SessionModel, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SessionModel s join fetch s.user where s.refreshTokenHash = :hash")
    Optional<SessionModel> findByRefreshTokenHashForUpdate(@Param("hash") String hash);

    void deleteByUserId(Long userId);
}
