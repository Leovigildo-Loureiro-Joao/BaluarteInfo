package com.igreja.api.utils;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.igreja.api.models.ComentarioModel;
import com.igreja.api.repositories.ComentarioCount;
import com.igreja.api.repositories.ComentarioLikeRepository;
import com.igreja.api.repositories.ComentarioRepository;

public final class ComentarioQueryCounts {

    private ComentarioQueryCounts() {
    }

    public static Map<Integer, Integer> likes(
            Collection<ComentarioModel> comentarios,
            ComentarioLikeRepository repository) {
        List<Integer> ids = comentarioIds(comentarios);
        if (ids.isEmpty()) {
            return Map.of();
        }
        return repository.countByComentarioIds(ids).stream()
                .collect(Collectors.toMap(ComentarioCount::comentarioId, count -> (int) count.total()));
    }

    public static Map<Integer, Integer> replies(
            Collection<ComentarioModel> comentarios,
            ComentarioRepository repository) {
        List<Integer> ids = comentarioIds(comentarios);
        if (ids.isEmpty()) {
            return Map.of();
        }
        return repository.countRepliesByParentIds(ids).stream()
                .collect(Collectors.toMap(ComentarioCount::comentarioId, count -> (int) count.total()));
    }

    private static List<Integer> comentarioIds(Collection<ComentarioModel> comentarios) {
        return comentarios.stream()
                .map(ComentarioModel::getId)
                .distinct()
                .toList();
    }
}
