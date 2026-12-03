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
public class NotificacaoCleanupJob implements InterruptableJob {
    private volatile boolean interrupted = false;

    @Override
    public void interrupt() throws UnableToInterruptJobException {
        interrupted = true;
    }


    private static final Logger log = LoggerFactory.getLogger(NotificacaoCleanupJob.class);

    @Autowired
    private NotificacaoService notificacaoService;
    @Autowired private RlsSystemContext rlsSystemContext;

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        try {
            var cleaned = rlsSystemContext.call(notificacaoService::cleanupConfigured);
            cleaned.ifPresent(count -> log.info("Cleanup de notificações (job): {} removidas.", count));
        } catch (Exception e) {
            log.error("Falha no cleanup de notificações.", e);
        }
    }
}

