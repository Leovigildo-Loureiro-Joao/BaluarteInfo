package com.igreja.api.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.igreja.api.models.PasswordResetTokenModel;

import jakarta.persistence.LockModeType;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetTokenModel, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select token from PasswordResetTokenModel token join fetch token.user where token.tokenHash = :hash")
    Optional<PasswordResetTokenModel> findByTokenHashForUpdate(@Param("hash") String hash);

    void deleteByUser_Id(Long userId);
}
