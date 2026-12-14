package ru.course.elibrary.model;

/** Описывает одну публикацию автора. */
public class Article {
    private final String title;
    private final String publicationPlace;
    private final int citations;

    /** Создаёт публикацию. */
    public Article(String title, String publicationPlace, int citations) {
        this.title = title;
        this.publicationPlace = publicationPlace;
        this.citations = citations;
    }

    /** Возвращает название публикации. */
    public String getTitle() {
        return title;
    }

    /** Возвращает место публикации. */
    public String getPublicationPlace() {
        return publicationPlace;
    }

    /** Возвращает количество цитирований. */
    public int getCitations() {
        return citations;
    }
}
