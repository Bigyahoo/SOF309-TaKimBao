# Nhật ký AI: Phân tích Stack Trace lỗi CI/CD và Unit Test

## 1. Ngữ cảnh & Mục tiêu
- Phân tích và sửa các cảnh báo, lỗi chạy Selenium UI Test trên GitHub Actions, lỗi HTTP 500 khi nạp dữ liệu mẫu (`/seed?force=true`), và các stack trace in ra console trong quá trình chạy Unit Test.

## 2. Câu lệnh đã gửi cho AI (Prompt)
**Lần 1 (Lỗi CDP warning + `searchHotelsByLocation` trả về 0 khách sạn):**
> "[INFO] Running com.vstay.ui.VstaySeleniumIT
> WARNING: Unable to find CDP implementation matching 157
> WARNING: Unable to find version of CDP to use for 157.0.8103.78...
> [ERROR] com.vstay.ui.VstaySeleniumIT.searchHotelsByLocation:89 Expected seeded hotels in Đà Nẵng (got 0). Check that /seed?force=true ran successfully before this test. ==> expected: <true> but was: <false>
> ...
> after pushing into github repo, actions run returns with this warning and errors
> in addition, junit tests artifact was not in the summerization section
> fix all of these."

**Lần 2 (Lỗi `/seed` HTTP 500 + Stack trace trong Unit Test):**
> "Selenium test in github action ran into an error while seeding database:
> Seed HTTP status: 500
> Lỗi nạp dữ liệu mẫu: Conversion = ';'ERROR: Seed endpoint failed (HTTP 500)
> java.util.UnknownFormatConversionException: Conversion = ';'
>     at java.base/java.lang.String.formatted(String.java:4207)
>     at com.vstay.servlet.DataSeederServlet.doGet(DataSeederServlet.java:134)
> ...
> In addition, while junit test did not fail, it did printed these error in run unit tests section
> java.lang.NumberFormatException: For input string: "!@#"
>     at com.vstay.servlet.CheckoutServlet.doGet(CheckoutServlet.java:48)
> java.lang.RuntimeException: DB write failure
>     at com.vstay.dao.BookingDAO.save(BookingDAO.java:35)"

## 3. Kết quả do AI sinh ra (Raw Output)
- **Cảnh báo CDP 157:** Nâng `<selenium.version>` trong `pom.xml` từ `4.20.0` lên `4.54.0` (đi kèm `selenium-devtools-v157` và `v158`).
- **Lỗi tìm kiếm `"Đà Nẵng"` ra 0 kết quả:** Thêm `<property name="hibernate.use_nationalized_character_data">true</property>` vào `src/main/resources/hibernate.cfg.xml` để Hibernate sinh cột `NVARCHAR` thay vì `VARCHAR` trên SQL Server; cập nhật `VstayDB` trong `.github/workflows/test.yml` dùng `COLLATE Vietnamese_CI_AS`.
- **Lỗi `UnknownFormatConversionException: Conversion = ';'` ở `/seed`:** Sửa `width: 90%;` thành `width: 90%%;` trong chuỗi HTML `.formatted(...)` ở `DataSeederServlet.java`, đồng thời trả về HTTP 500 trong khối `catch` để CI phát hiện lỗi seed ngay lập tức.
- **Stack trace trong Unit Test:**
  - Bắt riêng `NumberFormatException` trong `CheckoutServlet.doGet()` để redirect sạch về `/search`.
  - Thay toàn bộ `e.printStackTrace()` trong 9 Servlet bằng `java.util.logging.Logger` (`LOGGER.log(Level.SEVERE, ..., e)`).
  - Thêm `src/test/resources/logging.properties` (`com.vstay.servlet.level=OFF`) và cấu hình `maven-surefire-plugin` trong `pom.xml` trỏ `java.util.logging.config.file` tới file này khi chạy test.

## 4. Chỉnh sửa của Sinh viên & Lý do sửa
- Kiểm tra lại bằng `mvn clean test -Dtest="*Test,!*UITest,!*SeleniumTest,!*IT" -Dsurefire.failIfNoSpecifiedTests=false -DfailIfNoTests=false` và `mvn package -DskipTests`.
- Kết quả: 149/149 unit test pass, không còn bất kỳ stack trace nào in ra log Surefire, file `.war` đóng gói thành công và không còn lời gọi `printStackTrace` nào trong `src/main/java`.
