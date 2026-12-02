# Nhật ký AI: Chuyển đổi & Tối ưu Mã nguồn Kiểm thử UI sang TestNG

## 1. Ngữ cảnh & Mục tiêu
- Chuyển đổi bộ kiểm thử giao diện Selenium (`VstaySeleniumIT.java`) từ JUnit 5 sang **TestNG**, áp dụng các tính năng nâng cao: `groups = "smoke"`, `dependsOnMethods`, `@DataProvider` kiểm thử nhiều tài khoản, và `ITestListener` tự động chụp ảnh màn hình khi test thất bại.
- Đảm bảo 149 Unit Test JUnit 5 hiện có vẫn chạy độc lập bình thường mà không xung đột provider với TestNG trong Maven Surefire.

## 2. Câu lệnh đã gửi cho AI (Prompt)
> "https://testng.org/
> Configure the project to use testng
> attach tag groups = "smoke" and add constraint dependsOnMethods where necessary
> implement at least these feature:
> @dataprovider automatically test multiple accounts
> ITestListener - automatic screenshot on test fail"

## 3. Kết quả do AI sinh ra (Raw Output)
- **Tách Maven Profile trong `pom.xml`:**
  - Profile `unit-tests` (`activeByDefault=true`) dùng `surefire-junit-platform` và loại trừ `**/*IT.java`.
  - Profile `testng` (`-Ptestng`) dùng `surefire-testng` chạy `testng.xml`.
- **Thiết kế `VstaySeleniumIT.java` (TestNG):**
  - Gắn `groups = "smoke"` cho các ca kiểm thử chính (`homepageLoads`, `searchHotelsByLocation`, `loginPageLoads`, `loginWithMultipleAccounts`, `adminCreateAndDeleteHotel`).
  - Thiết lập `dependsOnMethods` (`searchHotelsByLocation` phụ thuộc `homepageLoads`; `loginWithMultipleAccounts` phụ thuộc `loginPageLoads`; `adminCreateAndDeleteHotel` phụ thuộc `loginWithMultipleAccounts`) sao cho tất cả dependency của nhóm `smoke` đều nằm trong nhóm `smoke` để chạy được `-Dgroups=smoke`.
  - Tạo `@DataProvider(name = "accountCredentials")` kiểm thử 4 kịch bản tài khoản (`demo@vstay.vn`, `admin@vstay.vn`, sai mật khẩu, tài khoản không tồn tại) và tách helper `submitLoginForm(email, password)` để tránh lặp code với `adminCreateAndDeleteHotel`.
- **Cài đặt `ScreenshotListener.java` (`ITestListener`) & `WebDriverProvider.java`:**
  - Trong `@AfterMethod`, chỉ gọi `quitDriver()` nếu test không fail (`result.getStatus() != ITestResult.FAILURE`) để giữ `WebDriver` còn sống cho `ScreenshotListener.onTestFailure()` chụp ảnh PNG lưu vào `target/screenshots/`, sau đó mới đóng driver trong khối `finally`.

## 4. Chỉnh sửa của Sinh viên & Lý do sửa
- Kiểm tra chạy `mvn clean test -Dtest="*Test,!*UITest,!*SeleniumTest,!*IT" -Dsurefire.failIfNoSpecifiedTests=false -DfailIfNoTests=false`: 149/149 unit test JUnit 5 chạy và pass hoàn toàn.
- Kiểm tra chạy `mvn test -Ptestng -Dgroups=smoke` khi chưa bật Tomcat local: xác nhận TestNG lọc đúng nhóm `smoke`, bỏ qua (Skip) 3 test phụ thuộc do 2 test gốc lỗi kết nối, và `ScreenshotListener` tự động lưu 2 ảnh chụp màn hình `.png` vào `target/screenshots/`.
