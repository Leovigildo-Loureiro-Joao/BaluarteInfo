package com.igreja.api.services;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.TimeoutException;

import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.igreja.api.dto.mensage.MensagemData;
import com.igreja.api.dto.mensage.MensagemDto;
import com.igreja.api.dto.mensage.MensagemPublicDto;
import com.igreja.api.enums.MensagemType;
import com.igreja.api.enums.StatusMensage;
import com.igreja.api.models.NotificacaoModel;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.Getter;
import lombok.Setter;

@Service
public class EmailSenderService {

    private static final Logger log = LoggerFactory.getLogger(EmailSenderService.class);


    @Value("${spring.mail.username}") // use spring.mail.username, não email.user!
    private String user;

    private final JavaMailSender mailSender;

    public EmailSenderService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void enviarMensagem(MensagemDto mensagemDto) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true);
        helper.setFrom(user);
        helper.setTo(mensagemDto.destino());
        helper.setSubject(mensagemDto.assunto());
        helper.setText(mensagemDto.descricao(), mensagemDto.descricao());
        mailSender.send(message);
    }



    public boolean EnviarAsPendentes(NotificacaoModel t) throws TimeoutException {
        try {
            enviarMensagem(new MensagemDto(t.getDescricao(), t.getAssunto(), t.getUser().getEmail()));
            t.setStatus(StatusMensage.ENVIADO);
            return true;
        } catch (Exception e) {
            log.error("Falha ao reenviar mensagem pendente (id={}, destino={}).", t.getId(), t.getUser().getEmail(), e);
            return false;
        }
    }
}
