
package com.igreja.api.services;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.logging.Level;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.igreja.api.dto.mensage.MensagemDto;
import com.igreja.api.enums.ConfigType;
import com.igreja.api.enums.NotificacaoType;
import com.igreja.api.models.ActividadeModel;
import com.igreja.api.models.ArtigoModel;
import com.igreja.api.models.MidiaModel;
import com.igreja.api.models.NotificacaoModel;
import com.igreja.api.models.UserModel;
import com.igreja.api.repositories.ArtigosRepository;
import com.igreja.api.repositories.ComentarioRepository;
import com.igreja.api.repositories.InscritosRepository;
import com.igreja.api.repositories.MidiaRepository;
import com.igreja.api.repositories.NotificacaoRepository;
import com.igreja.api.repositories.UserRepository;
import com.igreja.api.repositories.VistosRepository;
import com.igreja.api.utils.PageableLimits;

import jakarta.mail.MessagingException;

@Service
public class NotificacaoService {

    private static final Logger log = LoggerFactory.getLogger(NotificacaoService.class);
    private static final int WARNING_MARGIN = 5;

    @Value("${app.notificacoes.cleanup.enabled:true}")
    private boolean cleanupEnabled;

    @Value("${app.notificacoes.cleanup.read-retention-days:30}")
    private int cleanupReadRetentionDays;

    @Value("${app.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    private final NotificacaoRepository notificacaoRepository;
    private final ConfigService configService;
    private final ActividadeService actividadeService;
    private final UserService userService;
    private final EmailSenderService sendEmailService;
    private final EmailTemplateService emailTemplateService;
    private final InscritosRepository inscritosRepository;
    private final ComentarioRepository comentarioRepository;
    private final ArtigosRepository artigosRepository;
    private final MidiaRepository midiaRepository;
    private final VistosRepository vistosRepository;


    public NotificacaoService(
            NotificacaoRepository notificacaoRepository,
            ConfigService configService,
            ActividadeService actividadeService,
            UserService userService,
            EmailSenderService sendEmailService,
            EmailTemplateService emailTemplateService,
            InscritosRepository inscritosRepository,
            ComentarioRepository comentarioRepository,
            ArtigosRepository artigosRepository,
            VistosRepository vistosRepository,
            MidiaRepository midiaRepository) {

        this.notificacaoRepository = notificacaoRepository;
        this.configService = configService;
        this.actividadeService = actividadeService;
        this.userService = userService;
        this.sendEmailService = sendEmailService;
        this.emailTemplateService = emailTemplateService;
        this.inscritosRepository = inscritosRepository;
        this.comentarioRepository = comentarioRepository;
        this.artigosRepository = artigosRepository;
        this.midiaRepository = midiaRepository;
        this.vistosRepository = vistosRepository;
    }

    public List<NotificacaoModel> unread(int page, int size) {
        return notificacaoRepository
                .findByLido(false, PageableLimits.of(page, size))
                .getContent();
    }

    public int deleteRead(int page, int size) {
        int deletedCount = 0;

        for (NotificacaoModel notificacao : notificacaoRepository
                .findByLido(true, PageableLimits.of(page, size))) {

            notificacaoRepository.deleteById(notificacao.getId());
            deletedCount++;
        }

        return deletedCount;
    }

    public List<NotificacaoModel> all() {
        return notificacaoRepository.findAll();
    }

    public Page<NotificacaoModel> page(boolean unread, Pageable pageable) {
        return unread
                ? notificacaoRepository.findByLido(false, pageable)
                : notificacaoRepository.findAll(pageable);
    }

    public NotificacaoModel markAsRead(int id) {
        NotificacaoModel notificacao = notificacaoRepository.findById(id)
                .orElseThrow(() ->
                        new NoSuchElementException("A notificação não existe."));

        notificacao.setLido(true);

        return notificacaoRepository.save(notificacao);
    }

    public void notifyActividadeGaleria() {

        actividadeService.AllData().forEach(actividade -> {

            if (actividade.getDataEvento() == null) {
                return;
            }

            long comentarios = comentarioRepository.countByActividade(actividade);

            double limite = configService.numberValueOrDefault(
                    ConfigType.ComentarioLimiteActividade, 50);

            if (comentarios >= limite
                    && actividade.getDataEvento().isBefore(LocalDateTime.now())) {

                String assunto = actividadeLabel(actividade);

                String descricao = "A actividade " + assunto
                        + " atingiu " + comentarios
                        + " comentários e foi encerrada. "
                        + "Actualize a galeria para preservar e partilhar "
                        + "os momentos desta actividade.";

                createNotificationIfAbsent(
                        "GALERIA:ACTIVIDADE:" + actividade.getId(),
                        assunto,
                        descricao,
                        NotificacaoType.GALERIA
                );
            }
        });
    }

    public void notifyActividadeLimiteInscritos() {
        double totalInscritos = configService.numberValueOrDefault(
                ConfigType.IncritosLimiteActividade, 100);
        actividadeService.AllData().forEach(actividade -> {
            if (actividade.getDataEvento() == null) {
                return;
            }
            long inscritos = inscritosRepository.countByActividade(actividade);
            boolean proximoDoLimite = inscritos >= Math.max(
                    1, totalInscritos - WARNING_MARGIN);
            boolean actividadeFutura =
                    actividade.getDataEvento().isAfter(LocalDateTime.now());
            if (proximoDoLimite && actividadeFutura) {
                String assunto = actividadeLabel(actividade);
                String descricao = "A actividade " + assunto
                        + " já conta com " + inscritos
                        + " inscritos e está próxima do limite "
                        + "de inscrições configurado.";

                createNotificationIfAbsent(
                        "LIMITE_INSCRITOS:ACTIVIDADE:" + actividade.getId(),
                        assunto,
                        descricao,
                        NotificacaoType.LIMITE_INSCRITOS
                );
            }
        });
    }


    public void notifyActividadeLembrete() {
        actividadeService.AllData().forEach(actividade -> {
            if (actividade.getDataEvento() == null) {
                return;
            }

            LocalDateTime agora = LocalDateTime.now();
            long diferenca = ChronoUnit.DAYS.between(
                    agora, actividade.getDataEvento());

            if (diferenca >= 0 && diferenca <= 3) {
                String assunto = actividadeLabel(actividade);
                String data = actividade.getDataEvento()
                        .format(java.time.format.DateTimeFormatter.ofPattern(
                                "dd/MM/yyyy HH:mm"));

                String descricao = "A actividade " + assunto
                        + " vai acontecer em " + data
                        + ". Consulte os detalhes e prepare-se "
                        + "para participar.";

                createNotificationIfAbsent(
                        "LEMBRETE:ACTIVIDADE:" + actividade.getId(),
                        assunto,
                        descricao,
                        NotificacaoType.LEMBRETE
                );
            }
        });
    }


    public void notifyVistos() {
        double limite = configService.numberValueOrDefault(
                ConfigType.VisitasLimite, 100);
        long pos = 1;
        UserModel user = userService.findById(pos);
        midiaRepository.findAll().forEach(midia -> {
            String descricao = "multimédia "+ midia.getTitulo();
            notifyVistoByType("midia",midia,limite,descricao,user);
        });

         artigosRepository.findAll().forEach(artigo -> {
            String descricao = "do artigo "+ artigo.getTitulo();
            notifyVistoByType("midia",artigo,limite,descricao,user);
        });
    }

    public long contVistoByType(Object object){
        if(object instanceof ArtigoModel){
            ArtigoModel artigo=(ArtigoModel)object;
            return vistosRepository.countByArtigo(artigo);
        }
        if(object instanceof MidiaModel){
            MidiaModel midia=(MidiaModel)object;
            return vistosRepository.countByMidia(midia);
        }
        return 0;
    }

    private void notifyVistoByType(String type,Object object,double limite,String descricao,UserModel user){
        long totalVistos = contVistoByType(object);

        if (totalVistos >= limite) {

                String html = emailTemplateService.vistos(
                    user.getNome(),
                    descricao,
                    totalVistos,
                    frontendUrl + "/"+type
            );

            try {
                sendEmailService.enviarMensagem(
                    new MensagemDto(
                            descricao,
                            html,
                            user.getEmail()
                    )
                );
            } catch (MessagingException e) {
                log.error("Falha ao enviar notificação de visualizações por email.", e);
            }
            createAbsentNotification(object,descricao);

        }
    }

    public void createAbsentNotification(Object object,String descricao){
        if(object instanceof ArtigoModel){
            ArtigoModel artigo=(ArtigoModel)object;
           createNotificationIfAbsent(
                    "VISTOS:ARTIGO:" + artigo.getId(),
                    artigo.getTitulo(),
                    descricao,
                    NotificacaoType.VISTOS
            );
        }
        if(object instanceof MidiaModel){
            MidiaModel midia=(MidiaModel)object;
            createNotificationIfAbsent(
                    "VISTOS:MIDIA:" + midia.getId(),
                    midia.getTitulo(),
                    descricao,
                    NotificacaoType.VISTOS
            );
        }
    }

    public void notifyEmailUsersVideo(List<ActividadeModel> actividades) throws MessagingException{

        userService.findAll().forEach(user -> {
            actividades.forEach(actividade -> {
                if (actividade.getDataEvento() == null
                        || !actividade.getDataEvento().isBefore(LocalDateTime.now())) {
                    return;
                }
                String descricao = "Olá, " + user.nome() + "!\n\n"
                        + "O vídeo de apresentação da actividade "
                        + actividadeLabel(actividade)
                        + " já está disponível. "
                        + "Acede à nossa plataforma para o visualizar "
                        + "e conhecer melhor esta actividade.";
                try {
                    sendEmailService.enviarMensagem(
                            new MensagemDto(
                                    "Novo vídeo disponível",
                                    descricao,
                                    user.email()
                            )
                    );
                } catch (MessagingException e) {
                    log.error("Falha ao enviar notificação de vídeo por email.", e);
                }
            });
        });
    }

    public void notifyEmailUsersGaleria(List<ActividadeModel> actividades) throws MessagingException{
        userService.findAll().forEach(user -> {
            actividades.forEach(actividade -> {
                if (actividade.getDataEvento() == null
                        || !actividade.getDataEvento().isBefore(LocalDateTime.now())) {
                    return;
                }
                String html = emailTemplateService.galeria(
                        user.nome(),
                        actividadeLabel(actividade),
                        frontendUrl + "/galeria"
                );
                try {
                    sendEmailService.enviarMensagem(
                            new MensagemDto(
                                    "A galeria da actividade foi actualizada",
                                    html,
                                    user.email()
                            )
                    );
                } catch (MessagingException e) {
                    log.error("Falha ao enviar notificação de galeria por email.", e);
                }
            });
        });
    }

    public void test() throws MessagingException{
        String html = emailTemplateService.galeria(
                "TESTANDO",
                actividadeLabel(new ActividadeModel()),
                frontendUrl + "/galeria"
        );
        sendEmailService.enviarMensagem(
                new MensagemDto(
                        html,
                         "A galeria da actividade foi actualizada",
                        "leovigildojoao902@gmail.com"
                )
        );

    }

    public void notifyArtigo(List<ArtigoModel> artigos) throws MessagingException{

        userService.findAll().forEach(user -> {
            artigos.forEach(artigo -> {
                String descricao = "Olá, " + user.nome() + "!\n\n"
                        + "Temos um novo artigo disponível na nossa "
                        + "plataforma: " + artigo.getTitulo() + ".\n\n"
                        + "Acede à Igreja Baluarte para consultar "
                        + "o conteúdo completo.";

                try {
                    sendEmailService.enviarMensagem(
                            new MensagemDto(
                                    "Novo artigo disponível: " + artigo.getTitulo(),
                                    descricao,
                                    user.email()
                            )
                    );
                } catch (MessagingException e) {
                    log.error("Falha ao enviar notificação de artigo por email.", e);
                }
            });
        });
    }


    public long cleanupReadNotifications(int retentionDays) {
        int safeDays = Math.max(1, retentionDays);
        LocalDateTime cutoff = LocalDateTime.now().minusDays(safeDays);
        return notificacaoRepository
                .deleteByLidoIsTrueAndDataNotificacaoBefore(cutoff);
    }


    public Optional<Long> cleanupConfigured() {
        if (!cleanupEnabled) {
            return Optional.empty();
        }
        try {
            return Optional.of(
                    cleanupReadNotifications(cleanupReadRetentionDays)
            );
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    private void createNotificationIfAbsent(
            String refKey,
            String assunto,
            String descricao,
            NotificacaoType type) {

        if (refKey == null || refKey.isBlank()) {
            return;
        }

        if (notificacaoRepository.existsByRefKey(refKey)) {
            return;
        }

        NotificacaoModel notificacao = new NotificacaoModel();

        notificacao.setRefKey(refKey);
        notificacao.setAssunto(assunto);
        notificacao.setDescricao(descricao);
        notificacao.setDataNotificacao(LocalDateTime.now());
        notificacao.setLido(false);
        notificacao.setType(type);

        notificacaoRepository.save(notificacao);
    }

    private String actividadeLabel(ActividadeModel actividade) {
        if (actividade == null) {
            return "TESTANDO";
        }
        String titulo = actividade.getTitulo();
        if (titulo == null || titulo.isBlank()) {
            titulo = actividade.getTema();
        }
        Integer edicao = actividade.getEdicao();
        if (edicao != null && edicao > 0) {
            return titulo + " (Edição " + edicao + ")";
        }
        return titulo;
    }
}
