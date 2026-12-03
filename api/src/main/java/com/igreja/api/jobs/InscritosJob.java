package com.igreja.api.jobs;

import org.quartz.DisallowConcurrentExecution;
import org.quartz.InterruptableJob;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.quartz.UnableToInterruptJobException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

import com.igreja.api.services.NotificacaoService;
import com.igreja.api.components.RlsSystemContext;

@DisallowConcurrentExecution
public class InscritosJob implements InterruptableJob {
    private static final Logger log = LoggerFactory.getLogger(InscritosJob.class);
    private volatile boolean interrupted = false;

    @Autowired
    private NotificacaoService notificacaoService;
    @Autowired private RlsSystemContext rlsSystemContext;

    @Override
    public void interrupt() throws UnableToInterruptJobException {
        interrupted = true;
    }

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        try {
            rlsSystemContext.run(() -> notificacaoService.notifyActividadeLimiteInscritos());
        } catch (Exception e) {
            log.error("Falha ao executar job de notificação de limite de inscritos.", e);
            throw new JobExecutionException("Falha ao executar job de limite de inscritos.", e, false);
        }
    }
}
