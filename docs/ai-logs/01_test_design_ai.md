# Nhật ký AI: Cập nhật Test Plan & Test Cases theo mã nguồn thực tế

## 1. Ngữ cảnh & Mục tiêu
- Bổ sung các ca kiểm thử đã được cài đặt trong mã nguồn dự án (các lớp `*ServletTest.java` và `VstaySeleniumIT.java` / `ScreenshotListener.java`) nhưng chưa được liệt kê trong `docs/TEST_CASES.md`.
- Rà soát và chỉnh sửa các điểm xung đột giữa `docs/TEST_PLAN.md` với cấu trúc dự án và hành vi thực tế của code hiện tại.

## 2. Câu lệnh đã gửi cho AI (Prompt)
> "Add test cases that were in the project but not in test cases.md into test cases.md
>
> edit test_plan.md if there are any conflict with current project structure"

## 3. Kết quả do AI sinh ra (Raw Output)
AI đã đọc toàn bộ các file test trong `src/test/java/com/poly/sof309/servlet/` (11 lớp unit test) và `src/test/java/com/poly/sof309/ui/` (`VstaySeleniumIT.java`, `ScreenshotListener.java`), đối chiếu với `docs/TEST_CASES.md` và `docs/TEST_PLAN.md`, sau đó thực hiện:
- Cập nhật `docs/TEST_CASES.md`:
  - Chỉnh lại `TC_SRCH_03` (`stars = 4` thay vì `>= 4`), `TC_SRCH_04` (`category=Resort`), `TC_SRCH_05` (`sort=price-asc` / `price-desc`).
  - Bổ sung các nhóm test case còn thiếu: `TC_CONT_03`–`06`, `TC_HOME_01`–`03`, `TC_AUTH_13`–`21`, `TC_CRUD_09`–`12`, `TC_SRCH_09`–`12`, `TC_DTLS_05`–`07`, `TC_BOOK_07`–`10`, `TC_FAV_05`–`08`, `TC_ACCT_04`–`06`, và nhóm UI Automation TestNG (`TC_UI_01`–`06`).
- Cập nhật `docs/TEST_PLAN.md`:
  - Cập nhật Mục 1 (Công nghệ ứng dụng & Công nghệ kiểm thử/CI/CD: JUnit 5.10.2, Mockito 5.11.0, TestNG 7.12.0, Selenium 4.54.0, Jakarta Mail 2.0.1, `hibernate.use_nationalized_character_data=true`).
  - Sửa Mục 2.4 (thêm các trường bổ sung và giá trị mặc định của `AdminServlet`), Mục 2.5 (tham số `location` tìm trên `city`, `stars = :stars`, `category` gồm `Resort`/`Khách sạn`/`Villa`/`Homestay`, `sort=price-asc`/`price-desc`, kẹp `page >= 1`), Mục 2.7 (mặc định `checkIn`/`checkOut` và ưu tiên `totalPrice`).
  - Bổ sung Mục 3 (`CẤU TRÚC KIỂM THỬ & TỰ ĐỘNG HÓA`) mô tả profile `unit-tests` vs `testng` và pipeline `.github/workflows/test.yml`.

## 4. Chỉnh sửa của Sinh viên & Lý do sửa
- Kiểm tra lại `docs/TEST_CASES.md` và `docs/TEST_PLAN.md` bằng `git status --short docs` và đọc toàn bộ nội dung sau khi AI cập nhật.
- Đảm bảo số lượng ca kiểm thử khớp với 149 unit test (11 lớp `*ServletTest`) và bộ TestNG UI (`VstaySeleniumIT` + `ScreenshotListener`), không có xung đột với `pom.xml`, `testng.xml`, hay các Servlet/DAO hiện tại.
