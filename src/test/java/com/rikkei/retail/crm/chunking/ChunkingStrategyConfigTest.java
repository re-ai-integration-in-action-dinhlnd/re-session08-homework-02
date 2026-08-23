package com.rikkei.retail.crm.chunking;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TextSplitter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = {ChunkingStrategyConfig.class, ChunkingEvaluationService.class})
@DisplayName("Kiểm thử cấu hình TextSplitter Beans và Đánh giá Chiến lược Chunking")
class ChunkingStrategyConfigTest {

    @Autowired
    @Qualifier("workflowStepTokenSplitter")
    private TextSplitter workflowStepTokenSplitter;

    @Autowired
    @Qualifier("loyaltyPolicyHeaderSplitter")
    private TextSplitter loyaltyPolicyHeaderSplitter;

    @Nested
    @DisplayName("Kiểm thử Đăng ký Spring Beans")
    class BeanRegistrationTests {

        @Test
        @DisplayName("Xác thực Bean workflowStepTokenSplitter đã được đăng ký thành công trong Spring Context")
        void testWorkflowStepTokenSplitterBeanExists() {
            assertNotNull(workflowStepTokenSplitter, "Bean workflowStepTokenSplitter không được null");
        }

        @Test
        @DisplayName("Xác thực Bean loyaltyPolicyHeaderSplitter đã được đăng ký thành công trong Spring Context")
        void testLoyaltyPolicyHeaderSplitterBeanExists() {
            assertNotNull(loyaltyPolicyHeaderSplitter, "Bean loyaltyPolicyHeaderSplitter không được null");
        }
    }

    @Nested
    @DisplayName("Kiểm thử Tài liệu Loại A: Bảo toàn Ngữ cảnh Quy trình Tuần tự")
    class TypeADocumentTests {

        @Test
        @DisplayName("Tài liệu Loại A: Toàn bộ 5 bước quy trình hoàn tiền được giữ nguyên trong 1 chunk duy nhất, không bị đứt gãy")
        void testTypeADocumentPreservesAllSteps() {
            String workflowMarkdown = """
                    # QUY TRÌNH XỬ LÝ HOÀN TIỀN
                    - **Bước 1:** Tiếp nhận & Xác thực yêu cầu từ khách hàng trên hệ thống CRM.
                    - **Bước 2:** Kiểm tra điều kiện chứng từ và đối soát sao kê ngân hàng gốc.
                    - **Bước 3:** Khởi tạo lệnh hoàn tiền trên cổng CRM nội bộ và duyệt trong 2h.
                    - **Bước 4:** Kế toán phê duyệt & Chuyển khoản qua cổng liên ngân hàng.
                    - **Bước 5:** Gửi thông báo SMS/Email và cập nhật trạng thái Ticket sang ĐÃ HOÀN TIỀN.
                    """;

            Document doc = new Document(workflowMarkdown, Map.of("source", "refund-process.md"));
            List<Document> chunks = workflowStepTokenSplitter.apply(List.of(doc));

            assertNotNull(chunks);
            assertEquals(1, chunks.size(), "Quy trình tuần tự 5 bước phải được gói gọn trong 1 chunk (chunkSize = 800)");

            String chunkContent = chunks.get(0).getContent();
            assertTrue(chunkContent.contains("Bước 1"), "Chunk phải chứa Bước 1");
            assertTrue(chunkContent.contains("Bước 2"), "Chunk phải chứa Bước 2");
            assertTrue(chunkContent.contains("Bước 3"), "Chunk phải chứa Bước 3");
            assertTrue(chunkContent.contains("Bước 4"), "Chunk phải chứa Bước 4");
            assertTrue(chunkContent.contains("Bước 5"), "Chunk phải chứa Bước 5");
        }
    }

    @Nested
    @DisplayName("Kiểm thử Tài liệu Loại B: Header-based Chunking & Trích xuất Metadata Phân Cấp")
    class TypeBDocumentTests {

        @Test
        @DisplayName("Tài liệu Loại B: Phân tách theo cấu trúc tiêu đề và làm giàu Metadata phân cấp")
        void testTypeBDocumentHeaderSplitting() {
            String policyMarkdown = """
                    # Chương I: Quy Định Chung
                    ## Điều 1: Đối Tượng Áp Dụng
                    Chương trình áp dụng cho tất cả khách hàng cá nhân có quốc tịch Việt Nam mua sắm tại Rikkei Retail.
                    
                    ## Điều 2: Tiêu Chí Phân Hạng Thành Viên
                    Hệ thống gồm 4 hạng bậc: Bạc, Vàng, Bạch Kim và Kim Cương tính trên tổng chi tiêu 12 tháng.
                    
                    # Chương II: Quyền Lợi & Tích Điểm
                    ## Điều 3: Tỷ Lệ Tích Điểm
                    Mỗi 100,000 VND chi tiêu tích lũy từ 1 đến 5 điểm tương ứng từng hạng thành viên.
                    """;

            Document doc = new Document(policyMarkdown, Map.of("source", "loyalty-policy.md"));
            List<Document> chunks = loyaltyPolicyHeaderSplitter.apply(List.of(doc));

            assertNotNull(chunks);
            assertTrue(chunks.size() >= 3, "Tài liệu Loại B phải được phân tách thành ít nhất 3 chunks theo các Điều");

            // Kiểm tra metadata phân cấp
            for (Document chunk : chunks) {
                assertNotNull(chunk.getMetadata().get("header_h1"), "Metadata header_h1 phải tồn tại");
                assertNotNull(chunk.getMetadata().get("header_h2"), "Metadata header_h2 phải tồn tại");
                assertEquals("HEADER_BASED", chunk.getMetadata().get("strategy"));
            }
        }
    }
}
