package com.igreja.api.services;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
import com.igreja.api.repositories.VistosRepository;

@ExtendWith(MockitoExtension.class)
class NotificacaoServiceTest {

    @Mock
    private NotificacaoRepository notificacaoRepository;

    @Mock
    private ConfigService configService;

    @Mock
    private ActividadeService actividadeService;

    @Mock
    private UserService userService;

    @Mock
    private EmailSenderService mensagemService;

    @Mock
    private EmailTemplateService emailTemplateService;

    @Mock
    private InscritosRepository inscritosRepository;

    @Mock
    private ComentarioRepository comentarioRepository;

    @Mock
    private ArtigosRepository artigosRepository;

    @Mock
    private MidiaRepository midiaRepository;

    @Mock
    private VistosRepository vistosRepository;

    @InjectMocks
    private NotificacaoService notificacaoService;

    @Test
    void shouldCreateLimitNotificationWhenActivityIsNearCapacity() {
        ActividadeModel actividade = createActivity("Retiro", LocalDateTime.now().plusDays(4));

        when(configService.numberValueOrDefault(eq(ConfigType.IncritosLimiteActividade), anyDouble())).thenReturn(10d);
        when(actividadeService.AllData()).thenReturn(List.of(actividade));
        when(inscritosRepository.countByActividade(actividade)).thenReturn(5L);

        notificacaoService.notifyActividadeLimiteInscritos();

        ArgumentCaptor<NotificacaoModel> captor = ArgumentCaptor.forClass(NotificacaoModel.class);
        verify(notificacaoRepository).save(captor.capture());
        NotificacaoModel saved = captor.getValue();

        org.junit.jupiter.api.Assertions.assertEquals(NotificacaoType.LIMITE_INSCRITOS, saved.getType());
        org.junit.jupiter.api.Assertions.assertEquals("Retiro", saved.getAssunto());
        org.junit.jupiter.api.Assertions.assertTrue(saved.getDescricao().contains("próxima do limite"));
        org.junit.jupiter.api.Assertions.assertFalse(saved.isLido());
    }

    @Test
    void shouldNotCreateLimitNotificationForPastActivity() {
        ActividadeModel actividade = createActivity("Culto", LocalDateTime.now().minusDays(1));

        when(configService.numberValueOrDefault(eq(ConfigType.IncritosLimiteActividade), anyDouble())).thenReturn(10d);
        when(actividadeService.AllData()).thenReturn(List.of(actividade));
        when(inscritosRepository.countByActividade(actividade)).thenReturn(6L);

        notificacaoService.notifyActividadeLimiteInscritos();

        verify(notificacaoRepository, never()).save(any());
    }

    @Test
    void shouldCreateReminderNotificationForUpcomingActivity() {
        ActividadeModel actividade = createActivity("Conferência", LocalDateTime.now().plusDays(2));

        when(actividadeService.AllData()).thenReturn(List.of(actividade));
        when(notificacaoRepository.existsByRefKey(anyString())).thenReturn(false);

        notificacaoService.notifyActividadeLembrete();

        ArgumentCaptor<NotificacaoModel> captor = ArgumentCaptor.forClass(NotificacaoModel.class);
        verify(notificacaoRepository).save(captor.capture());
        NotificacaoModel saved = captor.getValue();

        org.junit.jupiter.api.Assertions.assertEquals(NotificacaoType.LEMBRETE, saved.getType());
        org.junit.jupiter.api.Assertions.assertEquals("Conferência", saved.getAssunto());
        org.junit.jupiter.api.Assertions.assertTrue(saved.getDescricao().contains("vai acontecer em"));
    }

    @Test
    void shouldNotCreateReminderNotificationWhenOneAlreadyExists() {
        ActividadeModel actividade = createActivity("Conferência", LocalDateTime.now().plusDays(1));

        when(actividadeService.AllData()).thenReturn(List.of(actividade));
        when(notificacaoRepository.existsByRefKey(anyString())).thenReturn(true);

        notificacaoService.notifyActividadeLembrete();

        verify(notificacaoRepository, never()).save(any());
    }

    @Test
    void shouldCreateGalleryNotificationForFinishedActivityWithEnoughComments() {
        ActividadeModel actividade = createActivity("Vigília", LocalDateTime.now().minusDays(2));

        when(configService.numberValueOrDefault(eq(ConfigType.ComentarioLimiteActividade), anyDouble())).thenReturn(3d);
        when(actividadeService.AllData()).thenReturn(List.of(actividade));
        when(comentarioRepository.countByActividade(actividade)).thenReturn(3L);
        when(notificacaoRepository.existsByRefKey(anyString())).thenReturn(false);

        notificacaoService.notifyActividadeGaleria();

        ArgumentCaptor<NotificacaoModel> captor = ArgumentCaptor.forClass(NotificacaoModel.class);
        verify(notificacaoRepository).save(captor.capture());
        NotificacaoModel saved = captor.getValue();

        org.junit.jupiter.api.Assertions.assertEquals(NotificacaoType.GALERIA, saved.getType());
        org.junit.jupiter.api.Assertions.assertEquals("Vigília", saved.getAssunto());
    }

    @Test
    void shouldCreateViewsNotificationForPopularArticle() {
        ArtigoModel artigo = new ArtigoModel();
        artigo.setTitulo("Estudo de Romanos");
        UserModel user = new UserModel();
        user.setNome("Admin");
        user.setEmail("admin@igreja.com");

        when(configService.numberValueOrDefault(eq(ConfigType.VisitasLimite), anyDouble())).thenReturn(3d);
        when(userService.findById(1L)).thenReturn(user);
        when(emailTemplateService.vistos(anyString(), anyString(), anyLong(), anyString())).thenReturn("<p>Notificação</p>");
        when(artigosRepository.findAll()).thenReturn(List.of(artigo));
        when(midiaRepository.findAll()).thenReturn(List.of());
        when(vistosRepository.countByArtigo(artigo)).thenReturn(3L);
        when(notificacaoRepository.existsByRefKey(anyString())).thenReturn(false);

        notificacaoService.notifyVistos();

        ArgumentCaptor<NotificacaoModel> captor = ArgumentCaptor.forClass(NotificacaoModel.class);
        verify(notificacaoRepository).save(captor.capture());
        NotificacaoModel saved = captor.getValue();

        org.junit.jupiter.api.Assertions.assertEquals(NotificacaoType.VISTOS, saved.getType());
        org.junit.jupiter.api.Assertions.assertEquals("Estudo de Romanos", saved.getAssunto());
        org.junit.jupiter.api.Assertions.assertTrue(saved.getDescricao().contains("visualizações"));
    }

    @Test
    void shouldNotCreateViewsNotificationWhenThresholdIsNotReached() {
        MidiaModel midia = new MidiaModel();
        midia.setTitulo("Trailer do congresso");

        when(configService.numberValueOrDefault(eq(ConfigType.VisitasLimite), anyDouble())).thenReturn(5d);
        when(artigosRepository.findAll()).thenReturn(List.of());
        when(midiaRepository.findAll()).thenReturn(List.of(midia));
        when(vistosRepository.countByMidia(midia)).thenReturn(2L);

        notificacaoService.notifyVistos();

        verify(notificacaoRepository, never()).save(any());
    }

    private ActividadeModel createActivity(String tema, LocalDateTime dataEvento) {
        ActividadeModel actividade = new ActividadeModel();
        actividade.setTema(tema);
        actividade.setTitulo(tema);
        actividade.setDataEvento(dataEvento);
        return actividade;
    }
}
