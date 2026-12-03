package com.igreja.api.services;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.igreja.api.dto.admin.AdminAuditLogDto;
import com.igreja.api.enums.AdminAuditType;
import com.igreja.api.models.AdminAuditLogModel;
import com.igreja.api.models.UserModel;
import com.igreja.api.repositories.AdminAuditLogRepository;
import com.igreja.api.repositories.UserRepository;
import com.igreja.api.utils.PageableLimits;
import com.igreja.api.utils.SecurityRoles;

@Service
public class AdminAuditLogService {

    private final AdminAuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final JdbcTemplate jdbcTemplate;

    public AdminAuditLogService(AdminAuditLogRepository auditLogRepository, UserRepository userRepository,
            JdbcTemplate jdbcTemplate) {
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public AdminAuditLogDto log(String userEmail, String acao, String detalhes, String ip, AdminAuditType tipo) {
        UserModel user = userRepository.findByEmail(userEmail).orElse(null);
        if (SecurityRoles.isAdmin(user)) {
            // On login routes no Spring Security principal exists yet; derive this elevation
            // from the persisted user's role after the password/Google credential was verified.
            jdbcTemplate.queryForObject("select set_config('app.is_admin', 'true', true)", String.class);
        }
        AdminAuditLogModel log = new AdminAuditLogModel();
        log.setUser(user);
        log.setAcao(acao);
        log.setDetalhes(detalhes);
        log.setIp(ip);
        log.setTipo(tipo == null ? AdminAuditType.INFO : tipo);
        return toDto(auditLogRepository.save(log));
    }

    public Page<AdminAuditLogDto> pageForUser(String userEmail, int page, int size, AdminAuditType tipo) {
        UserModel user = userRepository.findByEmail(userEmail).orElse(null);
        var pageable = PageableLimits.of(page, size);
        Page<AdminAuditLogModel> result = tipo == null
                ? auditLogRepository.findByUserOrderByDataDesc(user, pageable)
                : auditLogRepository.findByUserAndTipoOrderByDataDesc(user, tipo, pageable);
        return result.map(this::toDto);
    }

    private AdminAuditLogDto toDto(AdminAuditLogModel model) {
        return new AdminAuditLogDto(
                model.getId(),
                model.getAcao(),
                model.getDetalhes(),
                model.getIp(),
                model.getData(),
                model.getTipo());
    }
}
