package com.example.ao_reminder;

import androidx.annotation.Nullable;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.BufferedSource;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.TextNode;

final class ArticleBodyExtractor {

    private static final int MAX_HTML_BYTES = 5 * 1024 * 1024;
    private static final int MIN_BODY_LENGTH = 300;
    private static final int MIN_PARAGRAPH_LENGTH = 40;
    private static final int MIN_PARAGRAPHS = 2;

    private static final Pattern ACCESS_NOTICE = Pattern.compile(
            "^(?:続きを読む(?:にはログインが必要です)?"
                    + "|ログイン(?:してください|が必要です)?"
                    + "|会員登録(?:してください|が必要です)?"
                    + "|JavaScriptを有効にしてください)[。.!！]?$",
            Pattern.CASE_INSENSITIVE
    );

    private final OkHttpClient client = new OkHttpClient.Builder()
            .callTimeout(20, TimeUnit.SECONDS)
            .followSslRedirects(false)
            .build();

    @Nullable
    String fetchSummarizableText(String url) throws IOException {
        Request request = new Request.Builder()
                .url(url)
                .get()
                .build();

        try (Response response = client.newCall(request).execute()) {
            ResponseBody body = response.body();
            if (!response.isSuccessful() || body == null) {
                return null;
            }

            MediaType type = body.contentType();
            if (type != null
                    && !"html".equals(type.subtype())
                    && !"xhtml+xml".equals(type.subtype())) {
                return null;
            }

            BufferedSource source = body.source();
            if (source.request(MAX_HTML_BYTES + 1L)) {
                return null;
            }

            Charset charset = type == null ? null : type.charset();
            Document document = Jsoup.parse(
                    new ByteArrayInputStream(source.readByteArray()),
                    charset == null ? null : charset.name(),
                    response.request().url().toString()
            );
            return extractSummarizableText(document);
        }
    }

    @Nullable
    private String extractSummarizableText(Document document) {
        Element root = document.selectFirst("[itemprop=articleBody]");
        if (root == null) {
            root = document.selectFirst("article");
        }
        boolean hasArticleContainer = root != null;
        if (root == null) {
            root = document.selectFirst("main, [role=main]");
        }
        if (root == null) {
            return null;
        }

        root.select("nav, aside, footer, script, style, noscript, [hidden]")
                .remove();

        String plainText = root.text().trim();
        if (plainText.isEmpty() || ACCESS_NOTICE.matcher(plainText).matches()) {
            return null;
        }

        int substantialParagraphs = 0;
        for (Element paragraph : root.select("p")) {
            if (paragraph.text().trim().length() >= MIN_PARAGRAPH_LENGTH) {
                substantialParagraphs++;
            }
        }

        Element lastTextBlock = root.select("p, a, button").last();
        boolean endsWithAccessNotice = lastTextBlock != null
                && ACCESS_NOTICE.matcher(lastTextBlock.text().trim()).matches();

        if (!hasArticleContainer
                || plainText.length() < MIN_BODY_LENGTH
                || substantialParagraphs < MIN_PARAGRAPHS
                || endsWithAccessNotice) {
            return null;
        }

        for (Element block : root.select("h1, h2, h3, h4, p, li, pre")) {
            block.before(new TextNode("\n"));
        }
        return root.wholeText().trim();
    }
}