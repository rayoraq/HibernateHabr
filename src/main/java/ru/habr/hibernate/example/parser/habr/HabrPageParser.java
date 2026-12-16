package ru.habr.hibernate.example.parser.habr;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class HabrPageParser implements Parser<ArrayList<HabrArticle>> {

    private static final Logger log = LoggerFactory.getLogger(HabrPageParser.class);
    private static final Pattern HUB_SLUG = Pattern.compile("/hubs/([^/?#]+)");

    @Override
    public ArrayList<HabrArticle> Parse(Document document) {
        ArrayList<HabrArticle> result = new ArrayList<>();
        Elements articles = document.select(HabrSelectors.ARTICLE);
        log.info("Найдено карточек статей: {}", articles.size());

        for (Element article : articles) {
            try {
                HabrArticle p = new HabrArticle();

                String id = article.id();
                p.setId((id == null || id.isEmpty()) ? "unknown_" + result.size() : id);
                p.setFullTextUrl(resolveFullTextUrl(article));

                Element titleEl = article.selectFirst(HabrSelectors.TITLE_TEXT);
                p.setTitle(titleEl != null ? titleEl.text() : null);
                if (titleEl == null) log.warn("Нет заголовка у article id={}", article.id());

                Element authorEl = article.selectFirst(HabrSelectors.AUTHOR_NAME);
                p.setUsername(authorEl != null ? authorEl.text() : null);

                Element avatarEl = article.selectFirst(HabrSelectors.AUTHOR_AVATAR);
                p.setUserpic(avatarEl != null ? normalizeUrl(avatarEl.attr(HabrSelectors.ATTR_SRC)) : null);

                Element timeEl = article.selectFirst(HabrSelectors.PUBLISHED_TIME);
                if (timeEl != null) {
                    String dt = timeEl.attr(HabrSelectors.ATTR_DATETIME);
                    try {
                        p.setDatetimePublished(OffsetDateTime.parse(dt).toLocalDateTime());
                    } catch (Exception e) {
                        log.warn("Не удалось распарсить дату '{}': {}", dt, e.getMessage());
                    }
                }

                Element readEl = article.selectFirst(HabrSelectors.READING_TIME);
                p.setReadingTime(readEl != null ? readEl.text() : null);

                Element viewsEl = article.selectFirst(HabrSelectors.VIEWS_VALUE);
                if (viewsEl != null) {
                    try {
                        p.setViewCount(Integer.parseInt(viewsEl.attr(HabrSelectors.ATTR_TITLE)));
                    } catch (NumberFormatException e) {
                        log.warn("Не удалось распарсить просмотры: '{}'", viewsEl.attr(HabrSelectors.ATTR_TITLE));
                        p.setViewCount(0);
                    }
                }

                Element diffEl = article.selectFirst(HabrSelectors.DIFFICULTY);
                p.setDifficulty(diffEl != null ? diffEl.text() : null);

                List<HabrArticle.Hub> hubs = new ArrayList<>();
                for (Element hubLink : article.select(HabrSelectors.HUB_LINK)) {
                    Matcher m = HUB_SLUG.matcher(hubLink.attr(HabrSelectors.ATTR_HREF));
                    Element nameEl = hubLink.selectFirst("span");
                    String title = nameEl != null ? nameEl.text().trim() : "";
                    if (m.find() && !title.isEmpty()) hubs.add(new HabrArticle.Hub(m.group(1), title));
                }
                p.setHubs(hubs);

                List<String> labels = new ArrayList<>();
                for (Element labelEl : article.select(HabrSelectors.LABEL)) {
                    String label = labelEl.text().trim();
                    if (!label.isEmpty()) labels.add(label);
                }
                p.setVariantCases(labels);

                List<String> preview = new ArrayList<>();
                for (Element pEl : article.select(HabrSelectors.PREVIEW_PARAGRAPH)) {
                    String txt = pEl.text().trim();
                    if (!txt.isEmpty()) preview.add(txt);
                }
                p.setPreviewText(preview);

                Element coverEl = article.selectFirst(HabrSelectors.COVER_IMAGE);
                p.setImages(coverEl != null ? normalizeUrl(coverEl.attr(HabrSelectors.ATTR_SRC)) : null);

                result.add(p);
                log.debug("Обработана статья id={} — '{}'", p.getId(), p.getTitle());
            } catch (Exception e) {
                log.error("Ошибка парсинга article id={}: {}", article.id(), e.getMessage(), e);
            }
        }
        return result;
    }

    private static String resolveFullTextUrl(Element article) {
        String id = article.id();
        if (id != null && id.matches("\\d+")) {
            return HabrSelectors.SITE_BASE + "/ru/articles/" + id + "/";
        }
        Element link = article.selectFirst(HabrSelectors.TITLE_LINK);
        if (link == null) return null;
        String href = link.attr(HabrSelectors.ATTR_HREF);
        if (href.isBlank()) return null;
        return href.startsWith("/") ? HabrSelectors.SITE_BASE + href : href;
    }

    private static String normalizeUrl(String url) {
        if (url == null || url.isEmpty()) return null;
        if (url.startsWith("//")) return "https:" + url;
        return url;
    }
}
