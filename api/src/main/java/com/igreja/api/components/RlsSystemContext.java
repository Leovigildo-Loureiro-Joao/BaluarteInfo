package com.igreja.api.components;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.function.Supplier;

/** Explicit privileged context for trusted startup and Quartz work. */
@Component
public class RlsSystemContext {
    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate transaction;

    public RlsSystemContext(JdbcTemplate jdbcTemplate, PlatformTransactionManager transactionManager) {
        this.jdbcTemplate = jdbcTemplate;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    public void run(Runnable operation) {
        transaction.executeWithoutResult(status -> {
            jdbcTemplate.queryForObject(
                    "select set_config('app.user_id', '', true) || " +
                    "set_config('app.is_admin', 'true', true) || set_config('app.auth_flow', 'false', true)",
                    String.class);
            operation.run();
        });
    }

    public <T> T call(Supplier<T> operation) {
        return transaction.execute(status -> {
            jdbcTemplate.queryForObject(
                    "select set_config('app.user_id', '', true) || " +
                    "set_config('app.is_admin', 'true', true) || set_config('app.auth_flow', 'false', true)",
                    String.class);
            return operation.get();
        });
    }
}
