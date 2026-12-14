package ru.course.elibrary.io;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Читает и проверяет идентификаторы авторов из текстового файла. */
public class AuthorIdReader {
    private AuthorIdReader() {
    }

    /** Возвращает уникальные числовые идентификаторы из файла. */
    public static List<String> read(Path path) throws IOException {
        if (!Files.exists(path)) {
            throw new IOException("Файл не найден: " + path);
        }

        Set<String> ids = new LinkedHashSet<>();
        List<String> invalid = new ArrayList<>();
        for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
            String value = line.trim();
            if (value.isEmpty() || value.startsWith("#")) {
                continue;
            }
            if (value.matches("\\d+")) {
                ids.add(value);
            } else {
                invalid.add(value);
            }
        }

        if (!invalid.isEmpty()) {
            throw new IOException("Некорректный authorId: " + invalid.get(0));
        }
        if (ids.isEmpty()) {
            throw new IOException("В файле нет authorId");
        }
        return new ArrayList<>(ids);
    }
}
