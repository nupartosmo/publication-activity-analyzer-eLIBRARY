package ru.course.elibrary;

import ru.course.elibrary.io.AuthorIdReader;
import ru.course.elibrary.io.ReportWriter;
import ru.course.elibrary.model.AuthorReport;
import ru.course.elibrary.parser.HtmlParser;
import ru.course.elibrary.service.ElibraryClient;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Запускает анализ публикационной активности авторов. */
public class Main {
    private static final Logger LOGGER = LogManager.getLogger(Main.class);

    /** Запускает приложение и формирует общий отчёт.
     * @param args путь к файлу ID и необязательный путь к отчёту
     */
    public static void main(String[] args) {
        if (args.length < 1 || args.length > 2) {
            System.out.println("Использование: java -jar elibrary-analyzer.jar author_ids.txt [result.txt]");
            LOGGER.warn("Приложение запущено с неверным количеством аргументов");
            return;
        }

        Path idsPath = Path.of(args[0]);
        Path resultPath = args.length == 2 ? Path.of(args[1]) : Path.of("result.txt");

        try {
            List<String> ids = AuthorIdReader.read(idsPath);
            LOGGER.info("Начата обработка {} авторов", ids.size());
            ElibraryClient client = new ElibraryClient();
            HtmlParser parser = new HtmlParser();
            List<AuthorReport> reports = new ArrayList<>();

            for (String id : ids) {
                System.out.println("Загрузка автора " + id + "...");
                LOGGER.info("Обработка authorId={}", id);
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }
                try {
                    String html = client.loadAuthorPage(id);
                    String profileHtml = "";
                    try {
                        profileHtml = client.loadAuthorProfilePage(id);
                    } catch (IOException profileError) {
                        LOGGER.warn("Не удалось загрузить профиль автора {}", id);
                    }
                    reports.add(parser.parse(id, html, profileHtml));
                } catch (IOException | RuntimeException e) {
                    String message = explainError(e);
                    reports.add(AuthorReport.error(id, message));
                    LOGGER.error("Ошибка обработки authorId={}: {}", id, message);
                    System.out.println("Не удалось обработать автора " + id + ": " + message);
                }
            }

            new ReportWriter().write(resultPath, reports);
            LOGGER.info("Отчёт записан в {}", resultPath.toAbsolutePath());
            System.out.println("Готово. Результат записан в " + resultPath.toAbsolutePath());
        } catch (IOException e) {
            LOGGER.error("Ошибка запуска приложения: {}", e.getMessage());
            System.out.println("Ошибка: " + e.getMessage());
        }
    }

    private static String explainError(Exception exception) {
        Throwable current = exception;
        while (current != null) {
            if (current.getMessage() != null && current.getMessage().contains("PKIX")) {
                return "Java не доверяет сертификату eLIBRARY. "
                        + "Обновите JDK или добавьте сертификат сайта в truststore проекта";
            }
            current = current.getCause();
        }
        return exception.getMessage() == null ? "Неизвестная ошибка" : exception.getMessage();
    }
}
