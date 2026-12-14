# Remix Tiên Kiếm Ký (React + TypeScript)

Game 2.5D tu tiên kiếm hiệp màn hình ngang kiểu Ngọc Rồng Online, được chuyển thể sang React + TypeScript + Vite + Tailwind CSS với đồ họa HTML5 Canvas 60fps, âm thanh tổng hợp Web Audio API và lưu trữ đám mây Firebase Firestore.

## Tính năng chính

- **Đăng nhập Google & Lưu Cloud (Firebase)**: Tự động đồng bộ dữ liệu nhân vật (`users/{uid}/characters/main`), khóa cố định môn phái và giới tính khi tạo nhân vật, kèm chế độ chơi cục bộ trên trình duyệt (`localStorage`).
- **2 Môn Phái × 2 Giới Tính (4 Bộ Sprite Riêng)**:
  - **Kiếm Tu (Thanh Vân Kiếm Tông)**: Kiếm Tu Nam (Thương Tu Lục Ngọc) & Kiếm Tu Nữ (Long Nữ Lam Ngọc) — chém cận chiến bén nhạy kèm phóng kiếm khí xuyên phá.
  - **Ma Tu (U Minh Ma Cung)**: Ma Tu Nam (Ma Quân Huyết Miện) & Ma Tu Nữ (Cửu Vĩ Hồ Ly Hỏa) — tung chưởng lực tầm xa bạo phát ma hỏa.
- **Animation & Âm Thanh Chiến Đấu**: Chuyển động mượt mà cho chạy bộ, nhảy, rơi, tiếp đất, ngự không bay lượn và liên chiêu đánh thường đi kèm âm thanh Web Audio API.
- **Kho Đồ Hành Trang Trực Quan**: Hiển thị nhân vật đứng mây cùng 4 ô trang bị hoạt động (`Vũ Khí`, `Đạo Bào`, `Ngọc Bội`, `Hài Tu Tiên`), lưới túi đồ 6 cột và thao tác `Sử dụng / Trang bị`, `Tháo đồ`, `Bỏ ra` đồng bộ tức thời.
- **3 Bản Đồ & Boss**: Tiên Gia (Sư Phụ NPC, Tiên Tuyền hồi HP/KI, Lợn Rừng), Núi Phong Châu (Quỷ Cẩu), và Quỷ Vực (Boss Ma Tôn 1000 Máu, 100% chí mạng, chém cận chiến & chưởng pháp tầm xa).
- **Hệ Thống Tu Luyện & Trang Bị**: Tích lũy Sức Mạnh & Điểm Khí Vận, nâng chỉ số (`Máu`, `Linh Khí`, `Sức Đánh`, `Giáp`, `Chí Mạng`), học & nâng cấp tuyệt học môn phái, đột phá cảnh giới và mở Hào Quang tại mốc 1.500.000 Sức Mạnh.
- **Điều khiển**:
  - Cảm ứng / Chuột: Bàn di chuyển Âm Dương (trái/phải/nhảy & bay), nút Đánh thường, Skill 1-4, Đan hồi phục, tương tác NPC / Cổng dịch chuyển.
  - Bàn phím: `A/D` hoặc `←/→` di chuyển, `W/↑/Space` nhảy & ngự không bay, `J/Enter` đánh thường, `1-4` dùng kỹ năng, `E` tương tác, `H` dùng đan, `P` mở hồ sơ nhân vật.

## Phát triển

```bash
npm install
npm run dev
```
