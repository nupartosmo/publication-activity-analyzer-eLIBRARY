package ru.course.elibrary.service;

import io.restassured.RestAssured;
import io.restassured.response.Response;

import java.io.IOException;

/** Загружает страницы авторов через RestAssured. */
public class ElibraryClient {
    private static final String PAGE_URL = "https://www.elibrary.ru/author_items.asp?pubrole=100&show_refs=1&authorid=";
    private static final String PROFILE_URL = "https://www.elibrary.ru/author_profile.asp?id=";

    /** Возвращает HTML-страницу публикаций автора. */
    public String loadAuthorPage(String authorId) throws IOException {
        return loadPage(PAGE_URL + authorId);
    }

    /** Возвращает HTML-профиль автора с его ФИО. */
    public String loadAuthorProfilePage(String authorId) throws IOException {
        return loadPage(PROFILE_URL + authorId);
    }

    private String loadPage(String url) throws IOException {
        try {
            Response response = RestAssured
                    .given()
                    .relaxedHTTPSValidation()
                    .redirects().follow(true)
                    .redirects().max(10)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:121.0) Gecko/20100101 Firefox/121.0")
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .header("Accept-Language", "ru,en-US;q=0.7,en;q=0.3")
                    .header("Referer", "https://www.elibrary.ru/")
                    .cookie("SCookieGUID", "DF9549D7-67C2-4DC8-954F-965A5B5587EE")
                    .cookie("SUserID", "746999391")
                    .when()
                    .get(url)
                    .then()
                    .extract()
                    .response();

            int status = response.getStatusCode();
            if (status != 200) {
                throw new IOException("HTTP " + status);
            }

            String html = response.asString();
            if (html.contains("Ошибка в параметрах страницы") || html.contains("недостаточно прав")) {
                throw new IOException("Доступ ограничен");
            }

            return html;
        } catch (Exception e) {
            if (e instanceof IOException) {
                throw (IOException) e;
            }
            throw new IOException("Ошибка: " + e.getMessage(), e);
        }
    }
}
