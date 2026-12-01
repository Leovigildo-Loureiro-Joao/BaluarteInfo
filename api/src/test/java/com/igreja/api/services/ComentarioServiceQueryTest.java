package com.igreja.api.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import com.igreja.api.models.ComentarioModel;
import com.igreja.api.models.UserModel;
import com.igreja.api.repositories.ComentarioCount;
import com.igreja.api.repositories.ComentarioLikeRepository;
import com.igreja.api.repositories.ComentarioRepository;

@ExtendWith(MockitoExtension.class)
class ComentarioServiceQueryTest {

    @Mock
    private ComentarioRepository comentarioRepository;

    @Mock
    private ComentarioLikeRepository comentarioLikeRepository;

    @Mock
    private com.igreja.api.repositories.UserRepository userRepository;

    @Mock
    private com.igreja.api.repositories.ActividadeRepository actividadeRepository;

    @Mock
    private com.igreja.api.repositories.MidiaRepository midiaRepository;

    @Mock
    private com.igreja.api.repositories.ArtigosRepository artigosRepository;

    @InjectMocks
    private ComentarioService service;

    @Test
    void pageLoadsLikeCountsInOneBatchWithoutPerCommentQueries() {
        ComentarioModel comentario = new ComentarioModel();
        comentario.setId(42);
        comentario.setDescricao("A comment");
        comentario.setDataPublicacao(LocalDate.of(2026, 1, 1));
        UserModel user = new UserModel();
        user.setNome("Ada");
        user.setEmail("ada@example.test");
        user.setImg("https://example.test/avatar.png");
        comentario.setUser(user);

        when(comentarioRepository.findAllByParentIsNullOrderByDataPublicacaoDesc(any()))
                .thenReturn(new PageImpl<>(List.of(comentario), PageRequest.of(0, 10), 1));
        when(comentarioLikeRepository.countByComentarioIds(List.of(42)))
                .thenReturn(List.of(new ComentarioCount(42, 3)));

        var result = service.page(0, 10);

        assertEquals(3L, result.getContent().get(0).likes());
        verify(comentarioLikeRepository).countByComentarioIds(List.of(42));
        verify(comentarioLikeRepository, never()).countByComentario(any());
    }
}
