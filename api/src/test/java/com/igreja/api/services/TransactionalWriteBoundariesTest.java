package com.igreja.api.services;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

import com.igreja.api.dto.config.AdminConfigDto;
import com.igreja.api.dto.midia.ConnectMidiaDto;
import com.igreja.api.dto.midia.MidiaActividade;
import com.igreja.api.dto.midia.MidiaActividadeV;

class TransactionalWriteBoundariesTest {

    @Test
    void multiWriteConfigurationAndMediaMethodsHaveTransactionBoundaries() throws NoSuchMethodException {
        assertTransactional(ConfigService.class.getMethod("updateAdminConfig", AdminConfigDto.class));
        assertTransactional(MidiaService.class.getMethod("addMidia", MidiaActividadeV.class));
        assertTransactional(MidiaService.class.getMethod("addMidia", MidiaActividade.class));
        assertTransactional(MidiaService.class.getMethod("ConnectActividade", ConnectMidiaDto.class));
    }

    private static void assertTransactional(java.lang.reflect.Method method) {
        assertTrue(method.isAnnotationPresent(Transactional.class), method.toGenericString());
    }
}
