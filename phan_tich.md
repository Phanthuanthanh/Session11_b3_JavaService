# Phần 1 - Phân tích logic: Kịch bản tranh chấp tồn kho

**Tình huống:** Sản phẩm X đang có tổng số lượng tồn kho trong hệ thống là `8`.
1. **Bước 1:** Người dùng A thêm `5` sản phẩm X vào giỏ hàng cá nhân. (Hệ thống chấp nhận vì 5 < 8).
2. **Bước 2:** Ngay sau đó, người dùng B chốt đơn và thanh toán thành công `3` sản phẩm X. (Tồn kho thực tế trong Database bị trừ đi, chỉ còn lại: 8 - 3 = `5`).
3. **Bước 3:** Người dùng A vào lại trang giỏ hàng của mình, bấm nút `+` để cố gắng cập nhật số lượng sản phẩm X từ 5 lên thành `7`.

**Những điểm tiềm ẩn có thể gây lỗi nếu `ShoppingCartService` được thiết kế thiếu chặt chẽ:**

* **Lỗi dữ liệu cũ (Stale Data) dẫn đến bán vượt mức (Overselling):** Nếu hàm `updateProductQuantity` chỉ tính toán dựa trên số lượng chênh lệch (kiểm tra xem kho có đủ 2 cái dôi ra không) mà không chủ động gọi lại `productRepository.findById()` để lấy số tồn kho mới nhất (hiện chỉ còn 5), hệ thống sẽ cho phép A cập nhật lên 7. Kết quả là A thanh toán thành công 7 sản phẩm trong khi kho chỉ còn 5, gây ra lỗi vận hành nghiêm trọng.
* **Lỗi cập nhật sai giá niêm yết:** Theo quy tắc "Giá hiện hành", khi người dùng A thực hiện thao tác cập nhật số lượng, hệ thống phải quét lại giá mới nhất của sản phẩm X. Nếu Service không làm điều này, nó sẽ lấy mức giá cũ được lưu tạm trong giỏ hàng (CartItem). Điều này gây thất thoát doanh thu nếu trong khoảng thời gian từ Bước 1 đến Bước 3, siêu thị đã tăng giá sản phẩm X.
* **Xử lý ngoại lệ (Exception) không rõ ràng:** Khi người dùng A cố gắng cập nhật lên 7 (vượt quá tồn kho hiện tại là 5), nếu hệ thống không chủ động ném ra `IllegalArgumentException` với thông báo rành mạch (ví dụ: *"Sản phẩm không đủ số lượng"*), mà lại để chương trình tự sập và trả về lỗi `HTTP 500 Internal Server Error`, người dùng sẽ không hiểu chuyện gì đang xảy ra, dẫn đến trải nghiệm cực kỳ tồi tệ và có thể bỏ luôn giỏ hàng.