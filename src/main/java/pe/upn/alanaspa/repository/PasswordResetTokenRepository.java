package pe.upn.alanaspa.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.upn.alanaspa.model.PasswordResetToken;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    // Al pedir un enlace nuevo, los anteriores dejan de servir
    @Modifying
    @Query("update PasswordResetToken t set t.usado = true where t.usuarioId = :id and t.usado = false")
    void invalidarPendientes(@Param("id") Long usuarioId);
}
