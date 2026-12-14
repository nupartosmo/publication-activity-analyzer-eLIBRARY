package ru.course.elibrary.parser;

import ru.course.elibrary.model.Article;
import ru.course.elibrary.model.AuthorReport;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Извлекает сведения о публикациях из HTML-страницы автора. */
public class HtmlParser {
    private static final Pattern ROW_PATTERN = Pattern.compile("(?is)(<tr\\b[^>]*>.*?</tr>)");
    private static final Pattern CELL_PATTERN = Pattern.compile("(?is)<td\\b[^>]*>(.*?)</td>");
    private static final Pattern ITEM_PATTERN = Pattern.compile("(?is)<a\\b[^>]*href\\s*=\\s*['\"][^'\"]*item\\.asp[^'\"]*['\"][^>]*>(.*?)</a>");
    private static final Pattern PUBLICATION_ROW_PATTERN = Pattern.compile("(?is)<tr\\b[^>]*id\\s*=\\s*['\"](?:arw|brw)\\d+['\"][^>]*>(.*?)</tr>");
    private static final Pattern BOLD_TITLE_PATTERN = Pattern.compile("(?is)<td\\b[^>]*>\\s*<b\\b[^>]*>(.*?)</b>");
    private static final Pattern SOURCE_PATTERN = Pattern.compile("(?is)<font\\b[^>]*color\\s*=\\s*['\"]#?00008f['\"][^>]*>(.*?)</font>");
    private static final Pattern CITATION_PATTERN = Pattern.compile("(?is)(?:citation|citing|цитир)[^>]{0,180}>(\\d+)<");
    private static final Pattern TITLE_PATTERN = Pattern.compile("(?is)<title\\b[^>]*>(.*?)</title>");
    private static final Pattern HEADING_PATTERN = Pattern.compile("(?is)<h1\\b[^>]*>(.*?)</h1>");
    private static final Pattern PROFILE_NAME_PATTERN = Pattern.compile("(?is)<[^>]*color\\s*=\\s*['\"]#?F26C4F['\"][^>]*>\\s*<b\\b[^>]*>(.*?)</b>");

    /** Разбирает страницу и возвращает результаты анализа автора. */
    public AuthorReport parse(String authorId, String html) {
        return parse(authorId, html, "");
    }

    /** Разбирает страницу публикаций и профиль автора. */
    public AuthorReport parse(String authorId, String html, String profileHtml) {
        if (html == null || html.isBlank()) {
            throw new IllegalArgumentException("Сайт вернул пустую страницу");
        }

        try {
            java.nio.file.Files.writeString(
                java.nio.file.Path.of("debug_html_" + authorId + ".html"), 
                html, 
                java.nio.charset.StandardCharsets.UTF_8
            );
        } catch (Exception e) {
            // ignore
        }

        String authorName = findAuthorName(profileHtml);
        if (authorName.equals("Имя не найдено")) {
            authorName = findAuthorName(html);
        }
        List<Article> articles = new ArrayList<>();
        Matcher rowMatcher = ROW_PATTERN.matcher(html);
        while (rowMatcher.find()) {
            String row = rowMatcher.group(1);
            Matcher itemMatcher = ITEM_PATTERN.matcher(row);
            Matcher publicationRowMatcher = PUBLICATION_ROW_PATTERN.matcher(row);
            if (itemMatcher.find() || publicationRowMatcher.find()) {
                String title = findTitle(row);
                if (title.isBlank()) {
                    continue;
                }
                int citations = findCitations(row, getCells(row));
                String place = findSource(row);
                if (place.equals("Место публикации не найдено")) {
                    List<String> cells = getCells(row);
                    place = findPlace(cells, title);
                }
                articles.add(new Article(title, place, citations));
            }
        }
        if (articles.isEmpty()) {
            String hint = html.contains("show_refs") || html.contains("pubrole") 
                ? "Страница загружена, но не содержит таблицу публикаций. Возможно, у автора нет публикаций или требуется авторизация"
                : "Не найдены публикации. Проверьте authorId или доступность сайта";
            throw new IllegalArgumentException(hint);
        }
        return new AuthorReport(authorId, authorName, articles);
    }

    /** Ищет имя автора в заголовке страницы. */
    private String findAuthorName(String html) {
        if (html == null) {
            return "Имя не найдено";
        }
        Matcher profileName = PROFILE_NAME_PATTERN.matcher(html);
        if (profileName.find()) {
            String value = clean(profileName.group(1));
            if (!value.isBlank()) {
                return value;
            }
        }
        Matcher heading = HEADING_PATTERN.matcher(html);
        if (heading.find()) {
            String value = clean(heading.group(1));
            if (!value.isBlank()) {
                return value;
            }
        }

        Matcher title = TITLE_PATTERN.matcher(html);
        if (title.find()) {
            String value = clean(title.group(1));
            value = value.replace(" - eLIBRARY.RU", "").trim();
            if (!value.isBlank() && !value.equalsIgnoreCase("eLIBRARY.RU")) {
                return value;
            }
        }
        return "Имя не найдено";
    }

    /** Ищет название публикации в строке таблицы. */
    private String findTitle(String row) {
        Matcher link = ITEM_PATTERN.matcher(row);
        if (link.find()) {
            String content = link.group(1);
            return clean(content);
        }
        Matcher bold = BOLD_TITLE_PATTERN.matcher(row);
        if (bold.find()) {
            return clean(bold.group(1));
        }
        return "";
    }

    /** Ищет название источника публикации. */
    private String findSource(String row) {
        int secondTdStart = row.indexOf("<td", 1);
        if (secondTdStart == -1) {
            return "Место публикации не найдено";
        }
        String secondTd = row.substring(secondTdStart);
        
        Pattern fontPattern = Pattern.compile("(?s)<font\\s+color\\s*=\\s*['\"]#?00008f['\"][^>]*>(.*?)</font>");
        Matcher matcher = fontPattern.matcher(secondTd);
        
        while (matcher.find()) {
            String rawText = matcher.group(1);
            if (rawText.contains("<i>") && rawText.contains("</i>")) {
                continue;
            }
            String text = clean(rawText);
            if (!text.isEmpty() && !text.matches("^\\d+\\.$")) {
                return text;
            }
        }
        return "Место публикации не найдено";
    }

    /** Возвращает очищенный текст ячеек строки. */
    private List<String> getCells(String row) {
        List<String> cells = new ArrayList<>();
        Matcher matcher = CELL_PATTERN.matcher(row);
        while (matcher.find()) {
            cells.add(clean(matcher.group(1)));
        }
        return cells;
    }

    /** Извлекает число цитирований из строки публикации. */
    private int findCitations(String row, List<String> cells) {
        if (cells.size() > 0) {
            String lastCell = cells.get(cells.size() - 1);
            if (lastCell.matches("^\\d+$")) {
                return Integer.parseInt(lastCell);
            }
        }

        Matcher citationMatcher = CITATION_PATTERN.matcher(row);
        if (citationMatcher.find()) {
            return Integer.parseInt(citationMatcher.group(1));
        }

        for (int i = cells.size() - 1; i >= 0; i--) {
            if (cells.get(i).matches("^\\d+$")) {
                return Integer.parseInt(cells.get(i));
            }
        }
        return 0;
    }

    /** Определяет место публикации по ячейкам строки. */
    private String findPlace(List<String> cells, String title) {
        for (String cell : cells) {
            if (!cell.equals(title) && cell.length() > 3 && !cell.matches("\\d+")) {
                return cell;
            }
        }
        return "Место публикации не найдено";
    }

    /** Удаляет HTML-теги и лишние пробелы. */
    private String clean(String value) {
        String result = value.replaceAll("(?is)<br\\s*/?>", " ")
                .replaceAll("(?is)<[^>]+>", " ")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">");
        return result.replaceAll("\\s+", " ").trim();
    }
}
