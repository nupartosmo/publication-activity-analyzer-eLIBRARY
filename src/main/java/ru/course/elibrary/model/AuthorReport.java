package ru.course.elibrary.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Хранит результаты анализа одного автора. */
public class AuthorReport {
    private final String authorId;
    private final String fullName;
    private final List<Article> articles;
    private final int hIndex;
    private final String error;

    /** Создаёт успешный отчёт автора. */
    public AuthorReport(String authorId, String fullName, List<Article> articles) {
        this.authorId = authorId;
        this.fullName = fullName;
        this.articles = new ArrayList<>(articles);
        this.hIndex = calculateHIndex(articles);
        this.error = "";
    }

    private AuthorReport(String authorId, String error) {
        this.authorId = authorId;
        this.fullName = "Не удалось получить данные";
        this.articles = Collections.emptyList();
        this.hIndex = 0;
        this.error = error == null || error.isBlank() ? "Неизвестная ошибка" : error;
    }

    /** Создаёт отчёт с ошибкой обработки. */
    public static AuthorReport error(String authorId, String error) {
        return new AuthorReport(authorId, error);
    }

    /** Рассчитывает индекс Хирша по списку публикаций. */
    private static int calculateHIndex(List<Article> source) {
        List<Integer> citations = new ArrayList<>();
        for (Article article : source) {
            citations.add(article.getCitations());
        }
        citations.sort(Collections.reverseOrder());
        int result = 0;
        for (int i = 0; i < citations.size(); i++) {
            if (citations.get(i) >= i + 1) {
                result = i + 1;
            }
        }
        return result;
    }

    /** Возвращает идентификатор автора. */
    public String getAuthorId() {
        return authorId;
    }

    /** Возвращает имя автора. */
    public String getFullName() {
        return fullName;
    }

    /** Возвращает список публикаций. */
    public List<Article> getArticles() {
        return Collections.unmodifiableList(articles);
    }

    /** Возвращает индекс Хирша. */
    public int getHIndex() {
        return hIndex;
    }

    /** Возвращает количество публикаций без цитирования. */
    public long getZeroCitedCount() {
        long count = 0;
        for (Article article : articles) {
            if (article.getCitations() == 0) {
                count++;
            }
        }
        return count;
    }

    /** Возвращает текст ошибки. */
    public String getError() {
        return error;
    }

    /** Проверяет, была ли ошибка при обработке автора. */
    public boolean hasError() {
        return !error.isBlank();
    }
}
