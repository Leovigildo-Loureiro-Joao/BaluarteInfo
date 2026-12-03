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
public class GaleriaJob implements InterruptableJob {
    private static final Logger log = LoggerFactory.getLogger(GaleriaJob.class);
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
            rlsSystemContext.run(() -> notificacaoService.notifyActividadeGaleria());
        } catch (Exception e) {
            log.error("Falha ao executar job de notificação de galeria.", e);
            throw new JobExecutionException("Falha ao executar job de galeria.", e, false);
        }
    }
}
