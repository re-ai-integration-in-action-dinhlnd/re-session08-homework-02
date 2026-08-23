package com.rikkei.retail.crm.chunking;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.transformer.splitter.TextSplitter;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Lớp cấu hình Spring Boot khai báo các chiến lược Chunking tối ưu cho hệ thống CRM.
 * <p>
 * Định nghĩa 2 Bean TextSplitter chuyên biệt:
 * 1. workflowStepTokenSplitter: Dành riêng cho Tài liệu Loại A (Quy trình tuần tự có quan hệ chặt chẽ).
 * 2. loyaltyPolicyHeaderSplitter: Dành riêng cho Tài liệu Loại B (Quy chế nhiều chương mục).
 * </p>
 */
@Configuration
public class ChunkingStrategyConfig {

    private static final Logger log = LoggerFactory.getLogger(ChunkingStrategyConfig.class);

    /**
     * Bean 1: Chiến lược Token-based Chunking được tinh chỉnh riêng cho Tài liệu Loại A (Quy trình hoàn tiền).
     * <p>
     * Cấu hình tham số:
     * - defaultChunkSize = 800 tokens: Đủ rộng (~550-650 từ) để bao trọn toàn bộ chuỗi các bước (Bước 1 -> Bước 5)
     *   trong 1 chunk duy nhất, ngăn ngừa đứt gãy quan hệ nhân quả/tuần tự.
     * - minChunkSizeChars = 200 ký tự: Loại bỏ các đoạn văn ngắn vô nghĩa hoặc tiêu đề rỗng.
     * - minChunkLengthToEmbed = 5 tokens: Đảm bảo chunk có ít nhất 5 tokens có nghĩa trước khi gọi embedding.
     * - maxNumChunks = 10000: Ngưỡng trần an toàn, tránh cắt cụt tài liệu quy trình dài.
     * - keepSeparator = true: Giữ nguyên các dấu xuống dòng và định dạng danh sách số thứ tự.
     * </p>
     *
     * @return Bean TextSplitter tối ưu cho quy trình tuần tự (Loại A)
     */
    @Bean("workflowStepTokenSplitter")
    public TextSplitter workflowStepTokenSplitter() {
        log.info("Khởi tạo Bean TextSplitter: [workflowStepTokenSplitter] cho Tài liệu Quy trình Loại A");
        return new TokenTextSplitter(
                800,   // defaultChunkSize (tokens)
                200,   // minChunkSizeChars (ký tự tối thiểu)
                5,     // minChunkLengthToEmbed
                10000, // maxNumChunks
                true   // keepSeparator
        );
    }

    /**
     * Bean 2: Chiến lược Header-based Chunking dành riêng cho Tài liệu Loại B (Quy chế khách hàng thân thiết).
     * <p>
     * Cấu hình tham số:
     * - Phân mảnh tự nhiên theo các phân cấp Markdown (# Chương I, ## Điều 1...).
     * - minChunkSizeChars = 150 ký tự: Ngăn chặn việc tách các tiêu đề trơ trọi thành chunk rác.
     * - Tự động trích xuất tiêu đề Chương và Điều vào Metadata của từng Chunk để duy trì ngữ cảnh toàn cục.
     * </p>
     *
     * @return Bean TextSplitter tối ưu cho tài liệu phân cấp chương mục (Loại B)
     */
    @Bean("loyaltyPolicyHeaderSplitter")
    public TextSplitter loyaltyPolicyHeaderSplitter() {
        log.info("Khởi tạo Bean TextSplitter: [loyaltyPolicyHeaderSplitter] cho Tài liệu Quy chế Loại B");
        return new MarkdownHeaderSplitter(150);
    }
}
