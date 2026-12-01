
package com.igreja.api.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Service
public class EmailTemplateService {

    private static final String TEMPLATE_PATH = "email/";

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern(
                    "dd 'de' MMMM 'de' yyyy 'às' HH:mm",
                    Locale.forLanguageTag("pt-PT")
            );

    @Value("${app.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    private final TemplateEngine templateEngine;

    public EmailTemplateService(TemplateEngine templateEngine) {
        this.templateEngine = templateEngine;
    }

    /**
     * Notificação de actualização da galeria.
     */
    public String galeria(
            String nome,
            String actividade,
            String urlGaleria
    ) {
        Context context = new Context();
        context.setVariable("nome", nome);
        context.setVariable("actividade", actividade);
        context.setVariable("urlGaleria", urlGaleria);

        return render("galeria", context);
    }

    /**
     * Notificação de actividade próxima do limite de inscrições.
     */
    public String limiteInscritos(
            String nome,
            String actividade,
            long inscritos,
            long limite,
            String urlActividade
    ) {
        Context context = new Context();
        context.setVariable("nome", nome);
        context.setVariable("actividade", actividade);
        context.setVariable("inscritos", inscritos);
        context.setVariable("limite", limite);
        context.setVariable("urlActividade", urlActividade);

        return render("limite-inscritos", context);
    }

    /**
     * Lembrete de actividade.
     */
    public String lembrete(
            String nome,
            String actividade,
            LocalDateTime data,
            String urlActividade
    ) {
        Context context = new Context();
        context.setVariable("nome", nome);
        context.setVariable("actividade", actividade);
        context.setVariable(
                "data",
                data != null ? data.format(DATE_FORMATTER) : ""
        );
        context.setVariable("urlActividade", urlActividade);

        return render("lembrete", context);
    }

    /**
     * Notificação de visualizações de artigo ou conteúdo.
     */
    public String vistos(
            String nome,
            String titulo,
            long total,
            String urlConteudo
    ) {
        Context context = new Context();
        context.setVariable("nome", nome);
        context.setVariable("titulo", titulo);
        context.setVariable("total", total);
        context.setVariable("urlConteudo", urlConteudo);

        return render("vistos", context);
    }

    /**
     * Notificação de novo artigo publicado.
     */
    public String artigo(
            String nome,
            String titulo,
            String urlConteudo
    ) {
        Context context = new Context();
        context.setVariable("nome", nome);
        context.setVariable("titulo", titulo);
        context.setVariable("urlConteudo", urlConteudo);

        return render("artigo", context);
    }

    /**
     * Notificação de novo vídeo publicado.
     */
    public String video(
            String nome,
            String actividade,
            String urlVideo
    ) {
        Context context = new Context();
        context.setVariable("nome", nome);
        context.setVariable("actividade", actividade);
        context.setVariable("urlVideo", urlVideo);

        return render("video", context);
    }

    /**
     * Link seguro para redefinição da palavra-passe.
     */
    public String passwordRecovery(
            String nome,
            String resetLink,
            long validadeMinutos
    ) {
        Context context = new Context();
        context.setVariable("nome", nome);
        context.setVariable("resetLink", resetLink);
        context.setVariable("validadeMinutos", validadeMinutos);

        return render("password-recovery", context);
    }

    /**
     * Ficha de inscrição (enviada ao inscrito, com anexos PDF/QR).
     */
    public String inscricao(
            String nome,
            String email,
            String telefone,
            long idInscrito,
            String actividade,
            String moderador,
            String dataHora,
            List<String> programacao,
            String urlActividade
    ) {
        Context context = new Context();
        context.setVariable("nome", nome);
        context.setVariable("email", email);
        context.setVariable("telefone", telefone);
        context.setVariable("idInscrito", idInscrito);
        context.setVariable("actividade", actividade);
        context.setVariable("moderador", moderador);
        context.setVariable("dataHora", dataHora);
        context.setVariable("programacao", programacao != null ? programacao : List.of());
        context.setVariable("urlActividade", urlActividade);

        return render("inscricao", context);
    }

    /**
     * Processa o template Thymeleaf e devolve o HTML.
     */
    private String render(String template, Context context) {
        // Variáveis comuns a todos os templates.
        context.setVariable("ano", LocalDate.now().getYear());
        context.setVariable("urlPortal", frontendUrl);

        return templateEngine.process(
                TEMPLATE_PATH + template,
                context
        );
    }
}
