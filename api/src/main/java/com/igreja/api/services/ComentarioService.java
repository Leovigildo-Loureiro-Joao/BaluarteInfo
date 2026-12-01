package com.igreja.api.services;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.igreja.api.dto.comentario.Analise;
import com.igreja.api.dto.comentario.ComentarioAdminData;
import com.igreja.api.dto.comentario.ComentarioDto;
import com.igreja.api.dto.comentario.ComentarioRespostaDto;
import com.igreja.api.dto.comentario.ComentarioResult;
import com.igreja.api.dto.comentario.ComentarioStatusDto;
import com.igreja.api.dto.user.UserComentarioData;
import com.igreja.api.enums.ComentarioStatus;
import com.igreja.api.enums.ComentarioType;
import com.igreja.api.models.ActividadeModel;
import com.igreja.api.models.ArtigoModel;
import com.igreja.api.models.ComentarioModel;
import com.igreja.api.models.ComentarioLikeModel;
import com.igreja.api.models.MidiaModel;
import com.igreja.api.models.UserModel;
import com.igreja.api.repositories.ActividadeRepository;
import com.igreja.api.repositories.ArtigosRepository;
import com.igreja.api.repositories.ComentarioLikeRepository;
import com.igreja.api.repositories.ComentarioRepository;
import com.igreja.api.repositories.MidiaRepository;
import com.igreja.api.repositories.UserRepository;
import com.igreja.api.utils.AvatarUtils;
import com.igreja.api.utils.ComentarioQueryCounts;
import com.igreja.api.utils.PageableLimits;

import jakarta.validation.Valid;

@Service
public class ComentarioService {
    @Autowired
    private ComentarioRepository comentarioRepository;

    @Autowired
    private ComentarioLikeRepository comentarioLikeRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ActividadeRepository actividadeRepository;

    @Autowired
    private MidiaRepository midiaRepository;

    @Autowired
    private ArtigosRepository artigosRepository;

    public ComentarioResult save(ComentarioDto dto, String authenticatedEmail){
        UserModel user=userRepository.findByEmail(authenticatedEmail).orElseThrow();
        ComentarioModel comentario= new ComentarioModel();
        var seccao=Seccao(dto).orElseThrow(()-> new NoSuchElementException("Este dado ja foi eliminado da base de dados"));
        BeanUtils.copyProperties(dto, comentario);
        comentario.setUser(user);
        comentario.setDataPublicacao(LocalDate.now());
        comentario.setStatus(ComentarioStatus.ATIVO);
        comentario.setDenuncias(0);
        comentario=swSeccao(comentario,seccao);

        return toResult(comentarioRepository.save(comentario));
    }

    private ComentarioModel swSeccao(ComentarioModel comentario,Object seccao){
        if (seccao instanceof ArtigoModel) {
            comentario.setArtigo((ArtigoModel) seccao);
            return comentario;
        } else  if (seccao instanceof ActividadeModel) {
            comentario.setActividade((ActividadeModel) seccao);
            return comentario;
        } else if (seccao instanceof MidiaModel) {
            comentario.setMidia((MidiaModel) seccao);
            return comentario;
        } else {
            throw new IllegalArgumentException("Seccão invalida");
        }
    }

    public Optional<?> Seccao(ComentarioDto dto){
        switch (dto.seccao()) {
            case Actividade:
                return actividadeRepository.findById(dto.idSeccao());
            case Midia:
                return midiaRepository.findById(dto.idSeccao());
            default:
                return artigosRepository.findById(dto.idSeccao());
        }
    } 

    public ComentarioDto Select(int id,ComentarioType seccao)  {
        ComentarioModel comment= findByid(id);
        return new ComentarioDto(comment.getUser().getId(), id, seccao, comment.getDescricao());
     }

    public ComentarioModel findByid(int id)  {
        return comentarioRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Lamentamos mas este comentario não existe na base dados"));
     }

    public ComentarioResult edit(ComentarioDto dto,int id, String authenticatedEmail){
        ComentarioModel comentario=findByid(id);
        requireOwner(comentario, authenticatedEmail);
        comentario.setDescricao(dto.descricao());
        comentario.setDataPublicacao(LocalDate.now());
        return toResult(comentarioRepository.save(comentario));
    }

    public void delete(int id, String authenticatedEmail){
        ComentarioModel comentario=findByid(id);
        requireOwner(comentario, authenticatedEmail);
        comentarioRepository.delete(comentario);
    }

    private void requireOwner(ComentarioModel comentario, String authenticatedEmail) {
        if (comentario.getUser() == null || !comentario.getUser().getEmail().equalsIgnoreCase(authenticatedEmail)) {
            throw new org.springframework.security.access.AccessDeniedException("Não pode alterar comentário de outro utilizador.");
        }
    }

    public ComentarioDto analise(Analise analise) {
        ComentarioModel comentario=findByid(analise.id());
        BeanUtils.copyProperties(analise, comentario);
        comentario.setDataPublicacao(LocalDate.now());
        comentarioRepository.save(comentario);
        return Select(analise.id(), ComentarioType.Actividade);
    }

    public Page<ComentarioResult> page(int page, int size) {
        Pageable pageable = PageableLimits.of(page, size, Sort.by("dataPublicacao").descending());
        Page<ComentarioModel> result = comentarioRepository.findAllByParentIsNullOrderByDataPublicacaoDesc(pageable);
        Map<Integer, Integer> likes = ComentarioQueryCounts.likes(result.getContent(), comentarioLikeRepository);
        return result.map(model -> toResult(model, likes.getOrDefault(model.getId(), 0)));
    }

    public Page<ComentarioAdminData> pageAdmin(int page, int size, ComentarioStatus status, Boolean analise) {
        Pageable pageable = PageableLimits.of(page, size, Sort.by("dataPublicacao").descending());
        Page<ComentarioModel> result;
        if (status != null && analise != null) {
            result = comentarioRepository.findAllByParentIsNullAndStatusAndAnaliseOrderByDataPublicacaoDesc(status,
                    analise.booleanValue(), pageable);
        } else if (status != null) {
            result = comentarioRepository.findAllByParentIsNullAndStatusOrderByDataPublicacaoDesc(status, pageable);
        } else if (analise != null) {
            result = comentarioRepository.findAllByParentIsNullAndAnaliseOrderByDataPublicacaoDesc(
                    analise.booleanValue(), pageable);
        } else {
            result = comentarioRepository.findAllByParentIsNullOrderByDataPublicacaoDesc(pageable);
        }
        Map<Integer, Integer> likes = ComentarioQueryCounts.likes(result.getContent(), comentarioLikeRepository);
        Map<Integer, Integer> replies = ComentarioQueryCounts.replies(result.getContent(), comentarioRepository);
        return result.map(model -> toAdminData(
                model,
                likes.getOrDefault(model.getId(), 0),
                replies.getOrDefault(model.getId(), 0)));
    }

    public UserModel findAdminEmail(String email){
        return userRepository.findByEmail(email)
            .orElseThrow(
                () -> new NoSuchElementException("Este user mão existe verifique se o email esta correto")
            );
    }

    public ComentarioAdminData responder(int comentarioId, String adminEmail, @Valid ComentarioRespostaDto dto) {
        ComentarioModel parent = findByid(comentarioId);
        UserModel admin = findAdminEmail(adminEmail);

        ComentarioModel reply = new ComentarioModel();
        reply.setUser(admin);
        reply.setDescricao(dto.descricao());
        reply.setDataPublicacao(LocalDate.now());
        reply.setStatus(ComentarioStatus.ATIVO);
        reply.setDenuncias(0);
        reply.setAnalise(false);
        reply.setParent(parent);

        if (parent.getArtigo() != null) {
            reply.setArtigo(parent.getArtigo());
        } else if (parent.getMidia() != null) {
            reply.setMidia(parent.getMidia());
        } else if (parent.getActividade() != null) {
            reply.setActividade(parent.getActividade());
        }

        return toAdminData(comentarioRepository.save(reply));
    }

    public java.util.List<ComentarioAdminData> respostasAdmin(int comentarioId) {
        ComentarioModel parent = findByid(comentarioId);
        List<ComentarioModel> comments = comentarioRepository.findByParentOrderByDataPublicacaoAsc(parent);
        Map<Integer, Integer> likes = ComentarioQueryCounts.likes(comments, comentarioLikeRepository);
        return comments.stream()
                .map(model -> toAdminData(model, likes.getOrDefault(model.getId(), 0), 0))
                .toList();
    }

    public java.util.List<ComentarioResult> respostasPublicas(int comentarioId) {
        ComentarioModel parent = findByid(comentarioId);
        List<ComentarioModel> comments = comentarioRepository.findByParentOrderByDataPublicacaoAsc(parent);
        Map<Integer, Integer> likes = ComentarioQueryCounts.likes(comments, comentarioLikeRepository);
        return comments.stream()
                .map(model -> toResult(model, likes.getOrDefault(model.getId(), 0)))
                .toList();
    }

    public Page<UserComentarioData> pageForUser(String email, int page, int size) {
        UserModel user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NoSuchElementException("Este user mão existe verifique se o email esta correto"));
        Pageable pageable = PageableLimits.of(page, size, Sort.by("dataPublicacao").descending());
        Page<ComentarioModel> result = comentarioRepository.findByUserOrderByDataPublicacaoDesc(user, pageable);
        Map<Integer, Integer> likes = ComentarioQueryCounts.likes(result.getContent(), comentarioLikeRepository);
        return result.map(model -> toUserData(model, likes.getOrDefault(model.getId(), 0)));
    }

    private ComentarioResult toResult(ComentarioModel model) {
        return toResult(model, (int) comentarioLikeRepository.countByComentario(model));
    }

    private ComentarioResult toResult(ComentarioModel model, int likes) {
        UserModel user = model.getUser();
        return new ComentarioResult(
                model.getId(),
                user == null ? "" : AvatarUtils.resolveAvatar(user.getImg(), user.getEmail(), user.getNome()),
                user == null ? "" : user.getNome(),
                model.getDescricao(),
                model.isAnalise(),
                model.getDataPublicacao(),
                likes);
    }

    private ComentarioAdminData toAdminData(ComentarioModel model) {
        int respostas = model.getParent() == null ? (int) comentarioRepository.countByParent(model) : 0;
        int likes = (int) comentarioLikeRepository.countByComentario(model);
        return toAdminData(model, likes, respostas);
    }

    private ComentarioAdminData toAdminData(ComentarioModel model, int likes, int respostas) {
        ComentarioType seccao = null;
        int seccaoId = 0;
        String seccaoTitulo = "";
        if (model.getArtigo() != null) {
            seccao = ComentarioType.Artigo;
            seccaoId = model.getArtigo().getId();
            seccaoTitulo = model.getArtigo().getTitulo();
        } else if (model.getMidia() != null) {
            seccao = ComentarioType.Midia;
            seccaoId = model.getMidia().getId();
            seccaoTitulo = model.getMidia().getTitulo();
        } else if (model.getActividade() != null) {
            seccao = ComentarioType.Actividade;
            seccaoId = model.getActividade().getId();
            seccaoTitulo = model.getActividade().getTitulo();
        }

        UserModel user = model.getUser();
        Integer parentId = model.getParent() == null ? null : model.getParent().getId();
        return new ComentarioAdminData(
                model.getId(),
                seccao,
                seccaoId,
                seccaoTitulo,
                user == null ? 0 : user.getId(),
                user == null ? "" : user.getNome(),
                user == null ? "" : user.getEmail(),
                user == null ? "" : AvatarUtils.resolveAvatar(user.getImg(), user.getEmail(), user.getNome()),
                model.getDescricao(),
                model.getDataPublicacao(),
                likes,
                parentId,
                model.getStatus(),
                model.getDenuncias(),
                respostas);
    }

    private UserComentarioData toUserData(ComentarioModel model) {
        return toUserData(model, (int) comentarioLikeRepository.countByComentario(model));
    }

    private UserComentarioData toUserData(ComentarioModel model, int likes) {
        ComentarioType seccao = null;
        int seccaoId = 0;
        String seccaoTitulo = "";
        if (model.getArtigo() != null) {
            seccao = ComentarioType.Artigo;
            seccaoId = model.getArtigo().getId();
            seccaoTitulo = model.getArtigo().getTitulo();
        } else if (model.getMidia() != null) {
            seccao = ComentarioType.Midia;
            seccaoId = model.getMidia().getId();
            seccaoTitulo = model.getMidia().getTitulo();
        } else if (model.getActividade() != null) {
            seccao = ComentarioType.Actividade;
            seccaoId = model.getActividade().getId();
            seccaoTitulo = model.getActividade().getTitulo();
        }
        return new UserComentarioData(
                model.getId(),
                seccao,
                seccaoId,
                seccaoTitulo,
                model.getDescricao(),
                model.getDataPublicacao(),
                likes,
                model.getStatus());
    }

    public ComentarioAdminData updateStatus(int comentarioId, ComentarioStatusDto dto) {
        ComentarioModel comentario = findByid(comentarioId);
        comentario.setStatus(dto.status());
        if (dto.notaInterna() != null) {
            comentario.setNotaInterna(dto.notaInterna());
        }
        comentarioRepository.save(comentario);
        return toAdminData(comentario);
    }

    public int like(int comentarioId, String userEmail) {
        ComentarioModel comentario = findByid(comentarioId);
        UserModel user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new NoSuchElementException("Este user mão existe verifique se o email esta correto"));
        comentarioLikeRepository.findByComentarioAndUser(comentario, user)
                .orElseGet(() -> {
                    ComentarioLikeModel like = new ComentarioLikeModel();
                    like.setComentario(comentario);
                    like.setUser(user);
                    return comentarioLikeRepository.save(like);
                });
        return (int) comentarioLikeRepository.countByComentario(comentario);
    }

    public int unlike(int comentarioId, String userEmail) {
        ComentarioModel comentario = findByid(comentarioId);
        UserModel user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new NoSuchElementException("Este user mão existe verifique se o email esta correto"));
        comentarioLikeRepository.deleteByComentarioAndUser(comentario, user);
        return (int) comentarioLikeRepository.countByComentario(comentario);
    }
    
}
