package ru.course.elibrary.io;

import ru.course.elibrary.model.Article;
import ru.course.elibrary.model.AuthorReport;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Записывает результаты анализа в текстовый файл. */
public class ReportWriter {
    /** Формирует общий отчёт для списка авторов. */
    public void write(Path path, List<AuthorReport> reports) throws IOException {
        StringBuilder result = new StringBuilder();
        result.append("ОТЧЁТ ОБ АНАЛИЗЕ ПУБЛИКАЦИОННОЙ АКТИВНОСТИ\n");
        result.append("Дата формирования: ")
                .append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")))
                .append("\n\n");

        for (AuthorReport report : reports) {
            writeAuthor(result, report);
        }
        Files.writeString(path, result.toString(), StandardCharsets.UTF_8);
    }

    /** Записывает в общий текстовый буфер один блок автора. */
    private void writeAuthor(StringBuilder result, AuthorReport report) {
        result.append("Автор: ").append(report.getFullName())
                .append(" (authorId: ").append(report.getAuthorId()).append(")\n");
        if (report.hasError()) {
            result.append("Ошибка: ").append(report.getError()).append("\n\n");
            return;
        }

        result.append("Количество статей: ").append(report.getArticles().size()).append("\n");
        result.append("Статей с нулевым цитированием: ").append(report.getZeroCitedCount()).append("\n");
        result.append("Индекс Хирша: ").append(report.getHIndex()).append("\n");
        result.append("Статьи с нулевым цитированием:\n");

        int number = 1;
        for (Article article : report.getArticles()) {
            if (article.getCitations() == 0) {
                result.append(number++).append(") ")
                        .append(article.getTitle()).append("; ")
                        .append(article.getPublicationPlace()).append("\n");
            }
        }
        result.append("\n");
    }
}
