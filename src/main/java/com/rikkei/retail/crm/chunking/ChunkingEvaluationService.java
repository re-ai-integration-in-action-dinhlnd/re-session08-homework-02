package com.rikkei.retail.crm.chunking;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TextSplitter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Service thực thi kiểm thử và đánh giá hiệu năng 2 chiến lược Chunking trên tài liệu thực tế.
 */
@Service
public class ChunkingEvaluationService {

    private static final Logger log = LoggerFactory.getLogger(ChunkingEvaluationService.class);

    private final TextSplitter workflowStepTokenSplitter;
    private final TextSplitter loyaltyPolicyHeaderSplitter;

    public ChunkingEvaluationService(
            @Qualifier("workflowStepTokenSplitter") TextSplitter workflowStepTokenSplitter,
            @Qualifier("loyaltyPolicyHeaderSplitter") TextSplitter loyaltyPolicyHeaderSplitter) {
        this.workflowStepTokenSplitter = workflowStepTokenSplitter;
        this.loyaltyPolicyHeaderSplitter = loyaltyPolicyHeaderSplitter;
    }

    /**
     * Đánh giá phân mảnh Tài liệu Loại A với Token-based Splitter.
     */
    public List<Document> evaluateTypeADocument(Resource resource) throws IOException {
        log.info("========== ĐÁNH GIÁ PHÂN MẢNH TÀI LIỆU LOẠI A (QUY TRÌNH HOÀN TIỀN) ==========");
        String content = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        Document rawDoc = new Document(content, Map.of("source", resource.getFilename(), "doc_type", "TYPE_A_WORKFLOW"));

        List<Document> chunks = workflowStepTokenSplitter.apply(List.of(rawDoc));
        log.info("Kết quả Loại A: Sinh ra {} chunks.", chunks.size());
        for (int i = 0; i < chunks.size(); i++) {
            log.info("  [Chunk #{}] Chiều dài: {} chars | Preview: {}...", 
                    i + 1, chunks.get(i).getContent().length(), 
                    chunks.get(i).getContent().substring(0, Math.min(80, chunks.get(i).getContent().length())).replace("\n", " "));
        }
        return chunks;
    }

    /**
     * Đánh giá phân mảnh Tài liệu Loại B với Header-based Splitter.
     */
    public List<Document> evaluateTypeBDocument(Resource resource) throws IOException {
        log.info("========== ĐÁNH GIÁ PHÂN MẢNH TÀI LIỆU LOẠI B (QUY CHẾ THÀNH VIÊN) ==========");
        String content = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        Document rawDoc = new Document(content, Map.of("source", resource.getFilename(), "doc_type", "TYPE_B_POLICY"));

        List<Document> chunks = loyaltyPolicyHeaderSplitter.apply(List.of(rawDoc));
        log.info("Kết quả Loại B: Sinh ra {} chunks.", chunks.size());
        for (int i = 0; i < chunks.size(); i++) {
            log.info("  [Chunk #{}] Header: [{}] -> [{}] | Chiều dài: {} chars", 
                    i + 1, chunks.get(i).getMetadata().get("header_h1"), chunks.get(i).getMetadata().get("header_h2"),
                    chunks.get(i).getContent().length());
        }
        return chunks;
    }
}
