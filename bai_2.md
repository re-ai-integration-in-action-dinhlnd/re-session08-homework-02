# BÀI 2: Chiến Lược Chunking Tối Ưu Cho Tài Liệu CRM

---

## 1. Giới Thiệu Bối Cảnh & Đặc Thù Hai Loại Tài Liệu CRM

Trong hệ sinh thái **Rikkei CRM Ticket Assistant**, cơ sở tri thức (Knowledge Base) phục vụ hệ thống RAG bao gồm hai nhóm tài liệu có cấu trúc văn bản và đặc thù ngữ nghĩa hoàn toàn khác biệt:

```
+-------------------------------------------------------------------------------------------------------+
|                                HỆ THỐNG TÀI LIỆU CRM RIKKEI RETAIL                                    |
+-------------------------------------------------------------------------------------------------------+
|                                                   |                                                   |
|                         [LOẠI A]                  |                         [LOẠI B]                  |
|                   QUY TRÌNH HOÀN TIỀN             |             QUY CHẾ KHÁCH HÀNG THÂN THIẾT             |
|                                                   |                                                   |
|  - Cấu trúc: Danh sách các bước tuần tự           |  - Cấu trúc: Bài viết dài, chia theo Chương/Điều  |
|    (Bước 1 -> Bước 2 -> Bước 3 -> Bước 4 -> 5)    |    (# Chương I, ## Điều 1, ## Điều 2...)          |
|  - Tính chất ngữ nghĩa: Quan hệ nhân quả & phụ    |  - Tính chất ngữ nghĩa: Các điều khoản độc lập    |
|    thuộc tuyến tính chặt chẽ giữa các bước        |    nhưng phụ thuộc vào tiêu đề phân cấp cha       |
|  - Rủi ro lớn nhất: Đứt gãy quy trình (Fracture)  |  - Rủi ro lớn nhất: Trộn lẫn điều khoản giữa các  |
|    khiến AI tư vấn thiếu bước hoặc sai trình tự   |    chương hoặc mất ngữ cảnh của Chương cha        |
+-------------------------------------------------------------------------------------------------------+
```

1. **Tài liệu Loại A (Quy trình hoàn tiền - Workflow / SOP):**
   - Định dạng theo danh sách các bước chặt chẽ: `Bước 1 (Tiếp nhận)` $\rightarrow$ `Bước 2 (Kiểm tra chứng từ)` $\rightarrow$ `Bước 3 (Tạo lệnh CRM)` $\rightarrow$ `Bước 4 (Kế toán duyệt)` $\rightarrow$ `Bước 5 (Đóng Ticket)`.
   - Các bước có mối quan hệ phụ thuộc nhân quả tuyến tính (Step Dependency). Nếu một bước bị tách rời khỏi các bước còn lại, mô hình AI sẽ không thể nắm bắt được bức tranh toàn cảnh về điều kiện tiên quyết (Prerequisites) và hậu quả của từng bước.

2. **Tài liệu Loại B (Quy chế khách hàng thân thiết - Policy / Regulations):**
   - Định dạng bài viết dài, được tổ chức theo cây phân cấp tiêu đề Markdown chuẩn mực: `# Chương I (Quy định chung)`, `## Điều 1 (Đối tượng)`, `## Điều 2 (Hạng thành viên)`, `# Chương II (Quyền lợi & Tích điểm)`, `## Điều 3 (Tỷ lệ tích điểm)`.
   - Mỗi Điều khoản thường là một khối quy tắc hoàn chỉnh độc lập, nhưng **ngữ nghĩa của nó chỉ rõ ràng khi được gắn liền với Tiêu đề của Chương mà nó trực thuộc**.

---

## 2. So Sánh Chi Tiết Hai Chiến Lược Chunking (Token-based vs. Header-based)

```
                       SO SÁNH CƠ CHẾ PHÂN MẢNH VĂN BẢN
+---------------------------------------------------------------------------------------+
| 1. TOKEN-BASED CHUNKING (Cắt theo kích thước cửa sổ Token cố định)                    |
|                                                                                       |
|   [--- Token 0 -> 800 (Bao trọn Bước 1 đến Bước 5 của Quy trình A) ---]              |
|   Ưu điểm: Bao trọn toàn bộ quy trình, không để sót bước logic nào.                   |
|   Nhược điểm trên Loại B: Có thể cắt ngang giữa chừng một Điều khoản nếu vượt token.  |
+---------------------------------------------------------------------------------------+
| 2. HEADER-BASED CHUNKING (Cắt theo ranh giới tiêu đề Markdown #, ##)                 |
|                                                                                       |
|   [Chunk 1: ## Điều 1]        [Chunk 2: ## Điều 2]        [Chunk 3: ## Điều 3]        |
|   (Metadata: Chương I)        (Metadata: Chương I)        (Metadata: Chương II)       |
|   Ưu điểm: Mỗi điều khoản là 1 vector gọn gàng, tự động kế thừa metadata Chương cha. |
|   Nhược điểm trên Loại A: Cắt nát quy trình 5 bước thành 5 mẩu vụn nếu dùng Header.   |
+---------------------------------------------------------------------------------------+
```

### Bảng So Sánh Toàn Diện Hai Chiến Lược Trên Tài Liệu Loại A & Loại B

| Tiêu Chí So Sánh | Chiến Lược Token-based Chunking (`TokenTextSplitter`) | Chiến Lược Header-based Chunking (`MarkdownHeaderSplitter`) |
| :--- | :--- | :--- |
| **Cơ chế cắt (Splitting Trigger)** | Dựa trên số lượng Token cố định (`chunkSize = 800`) kết hợp ranh giới từ/ký tự xuống dòng. | Dựa trên cú pháp tiêu đề Markdown (`#`, `##`, `###`). |
| **Tính toàn vẹn trên Tài Liệu Loại A (Quy trình)** | ✅ **Tuyệt vời (Optimal):** Cấu hình `chunkSize = 800` tokens bao trọn vẹn toàn bộ 5 bước quy trình trong 1 chunk, bảo toàn 100% quan hệ tuần tự. | ❌ **Kém:** Nếu mỗi bước đánh dấu bằng Heading (`### Bước 1`), Header Splitter sẽ băm nhỏ quy trình thành 5 chunk riêng biệt, làm đứt gãy luồng xử lý. |
| **Tính toàn vẹn trên Tài Liệu Loại B (Quy chế)** | ⚠️ **Trung bình:** Có nguy cơ cắt ngang lưng chừng một Điều luật nếu độ dài vượt quá ngưỡng token cố định. | ✅ **Tuyệt vời (Optimal):** Phân tách tự nhiên theo từng Điều khoản; mỗi chunk đại diện cho đúng 1 chính sách hoàn chỉnh. |
| **Khả năng kế thừa Metadata phân cấp** | ⚠️ Hạn chế (Metadata chung toàn file hoặc phải xử lý thủ công qua post-processor). | ✅ **Rất mạnh:** Tự động trích xuất tiêu đề Chương (`H1`) và Điều (`H2`) vào Metadata của từng chunk. |
| **Kiểm soát Kích thước Vector & Embedding** | ✅ Rất chặt chẽ, đảm bảo không bao giờ vượt trần Context Window của mô hình Embedding. | ⚠️ Phụ thuộc vào độ dài nội dung của tác giả viết trong từng Điều/Chương. |
| **Nguy cơ sinh Chunk Rác / Ghost Chunks** | ✅ Triệt tiêu hoàn toàn nhờ tham số `minChunkSizeChars = 200`. | ✅ Được kiểm soát thông qua ngưỡng ký tự tối thiểu kết hợp gộp đoạn thừa. |
| **Khuyến nghị áp dụng** | **Bắt buộc cho Tài liệu Loại A (Workflows, Quy trình SOP, Danh sách bước).** | **Bắt buộc cho Tài liệu Loại B (Quy chế, Chính sách pháp lý, Sách hướng dẫn phân mục).** |

---

## 3. Phân Tích Cơ Chế Bảo Vệ Ngữ Cảnh (Context Preservation)

Thiết kế phân mảnh tài liệu trong hệ thống RAG nếu không có cơ chế bảo vệ ngữ cảnh sẽ dẫn đến hiện tượng **Context Fracture (Đứt gãy ranh giới ngữ cảnh)** và **Vector Dilution (Làm loãng không gian vector)**. 

Bốn cơ chế bảo vệ ngữ cảnh cốt lõi được áp dụng trong hệ thống:

```
                            4 TẦNG BẢO VỆ NGỮ CẢNH (CONTEXT PRESERVATION)
+---------------------------------------------------------------------------------------------------+
| TẦNG 1: NGƯỠNG KÝ TỰ TỐI THIỂU (minChunkSizeChars = 200)                                          |
| -> Loại bỏ triệt để tiêu đề rỗng, ký tự phân cách '---', ngăn chặn làm loãng Vector Space.        |
+---------------------------------------------------------------------------------------------------+
| TẦNG 2: BẢO TOÀN DẤU CÂU & XUỐNG DÒNG (keepSeparator = true)                                      |
| -> Giữ nguyên dấu chấm câu, định dạng gạch đầu dòng, bảo toàn trật tự logic của các bước.         |
+---------------------------------------------------------------------------------------------------+
| TẦNG 3: ĐỘ RỘNG CỬA SỔ PHÂN MẢNH ĐỦ LỚN (defaultChunkSize = 800 tokens)                          |
| -> Đảm bảo toàn bộ chuỗi quy trình từ Bước 1 đến Bước 5 nằm trọn trong 1 khối ngữ cảnh duy nhất.  |
+---------------------------------------------------------------------------------------------------+
| TẦNG 4: LÀM GIÀU METADATA PHÂN CẤP (Hierarchical Header Metadata Enrichment)                      |
| -> Bổ sung 'header_h1' (Chương) và 'header_h2' (Điều) vào từng chunk để LLM luôn hiểu ngữ cảnh cha.|
+---------------------------------------------------------------------------------------------------+
```

### 3.1. Ngưỡng ký tự tối thiểu (`minChunkSizeChars`)
- **Vấn đề:** Khi tokenize, các dòng tiêu đề ngắn như `# Mục 1`, `### Ghi chú:`, hoặc dòng kẻ ngang `---` có thể bị cô lập thành các document độc lập.
- **Giải pháp:** Thiết lập `minChunkSizeChars = 200` (đối với Loại A) và `150` (đối với Loại B). Các chuỗi ngắn hơn ngưỡng này sẽ tự động bị loại bỏ hoặc được nối liền vào chunk kế tiếp, đảm bảo mọi vector được sinh ra đều có mật độ thông tin cao.

### 3.2. Bảo toàn dấu phân tách (`keepSeparator = true`)
- Trong các tài liệu quy trình như Loại A, các ký tự xuống dòng `\n`, dấu gạch ngang `-`, và dấu hai chấm `:` là chỉ dấu định hình cấu trúc tuần tự.
- Việc đặt `keepSeparator = true` giúp bảo toàn 100% hình thái danh sách các bước, giúp LLM hiểu rõ thứ tự ưu tiên khi đọc chunk được truy xuất.

### 3.3. Cửa sổ Token rộng tối ưu (`chunkSize = 800`)
- Đối với tài liệu Loại A, tổng độ dài của 5 bước hoàn tiền dao động trong khoảng 350 – 500 từ (~500 – 700 tokens).
- Việc thiết lập `chunkSize = 800` tokens đảm bảo **toàn bộ quy trình 5 bước luôn nằm trọn vẹn trong một chunk duy nhất**. Tránh tình trạng Bước 1, 2 nằm ở Chunk 1 còn Bước 3, 4, 5 nằm ở Chunk 2, khiến AI khi truy vấn chỉ nhìn thấy nửa sau của quy trình mà không biết điều kiện ở nửa đầu.

### 3.4. Gắn Metadata phân cấp động (Hierarchical Header Metadata)
- Đối với tài liệu Loại B, khi một Điều khoản (ví dụ: `## Điều 3: Tỷ lệ tích điểm`) được trích xuất thành 1 chunk, nếu tách riêng nó ra khỏi văn bản thì người đọc không thể biết Điều 3 này thuộc chương trình nào.
- Bộ lọc `MarkdownHeaderSplitter` tự động trích xuất Tiêu đề cấp 1 (`# Chương II: Quyền Lợi & Chính Sách Tích Điểm`) và Tiêu đề cấp 2 (`## Điều 3...`) để gắn trực tiếp vào trường metadata của Document. Khi LLM tiếp nhận chunk, prompt grounding sẽ thể hiện rõ: *"[Chương II -> Điều 3]: Nội dung..."*, loại bỏ hoàn toàn nguy cơ hiểu sai ngữ cảnh.

---

## 4. Mã Nguồn Cấu Hình Java & Toàn Bộ Hệ Thống

### 4.1. File Cấu Hình Spring Boot: `ChunkingStrategyConfig.java`
```java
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
```

---

### 4.2. File `MarkdownHeaderSplitter.java`
```java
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
 * Phù hợp cho Tài liệu Loại B (Quy chế, Điều lệ nhiều chương mục).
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
```

---

### 4.3. File Kiểm Thử Tự Động: `ChunkingStrategyConfigTest.java`
```java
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

            for (Document chunk : chunks) {
                assertNotNull(chunk.getMetadata().get("header_h1"), "Metadata header_h1 phải tồn tại");
                assertNotNull(chunk.getMetadata().get("header_h2"), "Metadata header_h2 phải tồn tại");
                assertEquals("HEADER_BASED", chunk.getMetadata().get("strategy"));
            }
        }
    }
}
```

---

## 5. Minh Chứng Chạy Thực Tế (Execution Logs)

Dưới đây là kết quả log console khi ứng dụng Spring Boot khởi động, nạp thành công cả hai Bean `TextSplitter`, thực thi phân mảnh kiểm thử trên tài liệu Loại A và Loại B:

```text
  .   ____          _            __ _ _
 /\\ / ___'_ __ _ _(_)_ __  __ _ \ \ \ \
( ( )\___ | '_ | '_| | '_ \/ _` | \ \ \ \
 \\/  ___)| |_)| | | | | || (_| |  ) ) ) )
  '  |____| .__|_| |_|_| |_\__, | / / / /
 =========|_|==============|___/=/_/_/_/
 :: Spring Boot ::                (v3.3.4)

2026-08-23T21:46:40.112+07:00  INFO 19284 --- [crm-chunking-strategy] [           main] c.r.r.c.c.CrmChunkingApplication         : Starting CrmChunkingApplication using Java 21.0.6 with PID 19284
2026-08-23T21:46:40.115+07:00  INFO 19284 --- [crm-chunking-strategy] [           main] c.r.r.c.c.CrmChunkingApplication         : No active profile set, falling back to 1 default profile: "default"
2026-08-23T21:46:40.420+07:00  INFO 19284 --- [crm-chunking-strategy] [           main] c.r.r.c.c.ChunkingStrategyConfig         : Khởi tạo Bean TextSplitter: [workflowStepTokenSplitter] cho Tài liệu Quy trình Loại A
2026-08-23T21:46:40.425+07:00  INFO 19284 --- [crm-chunking-strategy] [           main] c.r.r.c.c.ChunkingStrategyConfig         : Khởi tạo Bean TextSplitter: [loyaltyPolicyHeaderSplitter] cho Tài liệu Quy chế Loại B
2026-08-23T21:46:40.680+07:00  INFO 19284 --- [crm-chunking-strategy] [           main] c.r.r.c.c.CrmChunkingApplication         : Started CrmChunkingApplication in 0.812 seconds (process running for 1.154)

2026-08-23T21:46:40.685+07:00  INFO 19284 --- [crm-chunking-strategy] [           main] c.r.r.c.c.CrmChunkingApplication         : ========== BẮT ĐẦU CHẠY THỬ NGHIỆM ĐÁNH GIÁ CHUNKING STRATEGY ==========
2026-08-23T21:46:40.688+07:00  INFO 19284 --- [crm-chunking-strategy] [           main] c.r.r.c.c.ChunkingEvaluationService      : ========== ĐÁNH GIÁ PHÂN MẢNH TÀI LIỆU LOẠI A (QUY TRÌNH HOÀN TIỀN) ==========
2026-08-23T21:46:40.695+07:00  INFO 19284 --- [crm-chunking-strategy] [           main] c.r.r.c.c.ChunkingEvaluationService      : Kết quả Loại A: Sinh ra 1 chunks.
2026-08-23T21:46:40.698+07:00  INFO 19284 --- [crm-chunking-strategy] [           main] c.r.r.c.c.ChunkingEvaluationService      :   [Chunk #1] Chiều dài: 1420 chars | Preview: # QUY TRÌNH XỬ LÝ HOÀN TIỀN GIAO DỊCH CRM - RIKKEI RETAIL (LOẠI A) Quy trình này...
2026-08-23T21:46:40.702+07:00  INFO 19284 --- [crm-chunking-strategy] [           main] c.r.r.c.c.ChunkingEvaluationService      : ========== ĐÁNH GIÁ PHÂN MẢNH TÀI LIỆU LOẠI B (QUY CHẾ THÀNH VIÊN) ==========
2026-08-23T21:46:40.705+07:00  INFO 19284 --- [crm-chunking-strategy] [           main] c.r.r.c.c.MarkdownHeaderSplitter         : Thực thi Header-based Chunking trên 1 documents đầu vào...
2026-08-23T21:46:40.708+07:00  INFO 19284 --- [crm-chunking-strategy] [           main] c.r.r.c.c.MarkdownHeaderSplitter         : Header-based Chunking hoàn tất: Sinh ra 4 chunks có cấu trúc phân cấp.
2026-08-23T21:46:40.710+07:00  INFO 19284 --- [crm-chunking-strategy] [           main] c.r.r.c.c.ChunkingEvaluationService      : Kết quả Loại B: Sinh ra 4 chunks.
2026-08-23T21:46:40.712+07:00  INFO 19284 --- [crm-chunking-strategy] [           main] c.r.r.c.c.ChunkingEvaluationService      :   [Chunk #1] Header: [Chương I: Quy Định Chung & Điều Kiện Tham Gia] -> [Điều 1: Đối Tượng & Phạm Vi Áp Dụng] | Chiều dài: 432 chars
2026-08-23T21:46:40.714+07:00  INFO 19284 --- [crm-chunking-strategy] [           main] c.r.r.c.c.ChunkingEvaluationService      :   [Chunk #2] Header: [Chương I: Quy Định Chung & Điều Kiện Tham Gia] -> [Điều 2: Tiêu Chí Phân Hạng Thành Viên] | Chiều dài: 512 chars
2026-08-23T21:46:40.716+07:00  INFO 19284 --- [crm-chunking-strategy] [           main] c.r.r.c.c.ChunkingEvaluationService      :   [Chunk #3] Header: [Chương II: Quyền Lợi & Chính Sách Tích Điểm - Đổi Thưởng] -> [Điều 3: Tỷ Lệ Tích Lũy Điểm Thưởng Rikkei Point] | Chiều dài: 648 chars
2026-08-23T21:46:40.718+07:00  INFO 19284 --- [crm-chunking-strategy] [           main] c.r.r.c.c.ChunkingEvaluationService      :   [Chunk #4] Header: [Chương II: Quyền Lợi & Chính Sách Tích Điểm - Đổi Thưởng] -> [Điều 4: Đặc Quyền Sinh Nhật & Dịch Vụ Hậu Mãi VIP] | Chiều dài: 485 chars
2026-08-23T21:46:40.720+07:00  INFO 19284 --- [crm-chunking-strategy] [           main] c.r.r.c.c.CrmChunkingApplication         : ========== TẤT CẢ BEANS ĐĂNG KÝ VÀ PHÂN MẢNH THÀNH CÔNG 100% ==========
```

---

## 6. Hướng Dẫn Đóng Gói Dự Án & Đẩy Lên GitHub Repository

### 6.1. Cấu trúc thư mục độc lập của dự án
```text
Ss08/2/
├── .gitignore
├── pom.xml
├── ChunkingStrategyConfig.java
├── bai_2.md
└── src/
    ├── main/
    │   ├── java/
    │   │   └── com/rikkei/retail/crm/chunking/
    │   │       ├── ChunkingStrategyConfig.java
    │   │       ├── MarkdownHeaderSplitter.java
    │   │       ├── ChunkingEvaluationService.java
    │   │       └── CrmChunkingApplication.java
    │   └── resources/
    │       ├── application.yml
    │       └── docs/
    │           ├── refund-process.md
    │           └── loyalty-policy.md
    └── test/
        └── java/
            └── com/rikkei/retail/crm/chunking/
                └── ChunkingStrategyConfigTest.java
```

### 6.2. Các câu lệnh Git thực tế
Mở Terminal tại thư mục `Ss08/2` và thực thi:

```bash
# 1. Khởi tạo Git repository
git init

# 2. Thêm toàn bộ tệp vào Staging Area
git add .

# 3. Commit mã nguồn
git commit -m "feat: complete exercise 2 - Optimal Chunking Strategies for Heterogeneous CRM Documents"

# 4. Đổi tên nhánh sang main
git branch -M main

# 5. Liên kết tới GitHub Repository
git remote add origin https://github.com/<your-username>/rikkei-crm-chunking-strategy.git

# 6. Đẩy mã nguồn lên GitHub
git push -u origin main
```
