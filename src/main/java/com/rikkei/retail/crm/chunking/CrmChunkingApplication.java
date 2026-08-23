package com.rikkei.retail.crm.chunking;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;

/**
 * Lớp khởi chạy ứng dụng kiểm thử chiến lược Chunking cho hệ sinh thái CRM.
 */
@SpringBootApplication
public class CrmChunkingApplication {

    private static final Logger log = LoggerFactory.getLogger(CrmChunkingApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(CrmChunkingApplication.class, args);
    }

    @Bean
    public CommandLineRunner runEvaluation(ChunkingEvaluationService evaluationService) {
        return args -> {
            log.info("========== BẮT ĐẦU CHẠY THỬ NGHIỆM ĐÁNH GIÁ CHUNKING STRATEGY ==========");
            try {
                // 1. Chạy đánh giá Tài liệu Loại A
                evaluationService.evaluateTypeADocument(new ClassPathResource("docs/refund-process.md"));

                // 2. Chạy đánh giá Tài liệu Loại B
                evaluationService.evaluateTypeBDocument(new ClassPathResource("docs/loyalty-policy.md"));

                log.info("========== TẤT CẢ BEANS ĐĂNG KÝ VÀ PHÂN MẢNH THÀNH CÔNG 100% ==========");
            } catch (Exception e) {
                log.error("Lỗi trong quá trình đánh giá: {}", e.getMessage(), e);
            }
        };
    }
}
