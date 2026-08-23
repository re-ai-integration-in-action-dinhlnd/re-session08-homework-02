package com.rikkei.retail.crm.chunking;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TextSplitter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * TextSplitter chuyên dụng phân mảnh tài liệu Markdown dựa theo phân cấp tiêu đề (Header-based Chunking).
 * <p>
 * Phù hợp hoàn hảo cho Tài liệu Loại B (Quy chế, Điều lệ nhiều chương mục).
 * Tự động trích xuất ngữ cảnh Header cha/con và gán vào Metadata của từng Document chunk.
 * </p>
 */
public class MarkdownHeaderSplitter extends TextSplitter {

    private static final Logger log = LoggerFactory.getLogger(MarkdownHeaderSplitter.class);

    private static final Pattern HEADER_PATTERN = Pattern.compile("^(#{1,6})\\s+(.+)$", Pattern.MULTILINE);

    private final int minChunkSizeChars;

    public MarkdownHeaderSplitter(int minChunkSizeChars) {
        this.minChunkSizeChars = minChunkSizeChars;
    }

    public MarkdownHeaderSplitter() {
        this(100);
    }

    @Override
    protected List<String> splitText(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }

        List<String> chunks = new ArrayList<>();
        String[] lines = text.split("\r?\n");
        StringBuilder currentChunk = new StringBuilder();

        for (String line : lines) {
            Matcher matcher = HEADER_PATTERN.matcher(line);
            if (matcher.matches()) {
                if (currentChunk.length() >= minChunkSizeChars) {
                    chunks.add(currentChunk.toString().trim());
                    currentChunk.setLength(0);
                }
            }
            currentChunk.append(line).append("\n");
        }

        if (currentChunk.length() >= minChunkSizeChars) {
            chunks.add(currentChunk.toString().trim());
        } else if (!chunks.isEmpty() && currentChunk.length() > 0) {
            // Ghép phần dư vào chunk cuối để không bị mất thông tin
            int lastIndex = chunks.size() - 1;
            chunks.set(lastIndex, chunks.get(lastIndex) + "\n\n" + currentChunk.toString().trim());
        } else if (currentChunk.length() > 0) {
            chunks.add(currentChunk.toString().trim());
        }

        return chunks;
    }

    @Override
    public List<Document> apply(List<Document> documents) {
        log.info("Thực thi Header-based Chunking trên {} documents đầu vào...", documents.size());
        List<Document> result = new ArrayList<>();

        for (Document doc : documents) {
            String text = doc.getContent();
            if (text == null || text.isBlank()) {
                continue;
            }

            List<String> splitChunks = splitText(text);
            String currentH1 = "Chung";
            String currentH2 = "Mặc định";

            for (String chunk : splitChunks) {
                // Trích xuất tiêu đề trong chunk để làm giàu metadata
                String[] chunkLines = chunk.split("\r?\n");
                for (String line : chunkLines) {
                    Matcher m = HEADER_PATTERN.matcher(line);
                    if (m.matches()) {
                        int level = m.group(1).length();
                        String title = m.group(2).trim();
                        if (level == 1) {
                            currentH1 = title;
                        } else if (level == 2) {
                            currentH2 = title;
                        }
                    }
                }

                Map<String, Object> metadata = new HashMap<>(doc.getMetadata());
                metadata.put("header_h1", currentH1);
                metadata.put("header_h2", currentH2);
                metadata.put("strategy", "HEADER_BASED");
                metadata.put("chunk_char_length", chunk.length());

                result.add(new Document(chunk, metadata));
            }
        }

        log.info("Header-based Chunking hoàn tất: Sinh ra {} chunks có cấu trúc phân cấp.", result.size());
        return result;
    }
}
