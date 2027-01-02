package app.tv5_phienchoi.dao;

import app.tv1_nentang.db.DBConnect;
import app.tv3_banbia.model.BanBia;
import app.tv4_dichvu.model.DichVu;
import app.tv5_phienchoi.model.ChiTietHD;
import app.tv5_phienchoi.model.HoaDon;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * TV 5: DAO xử lý nghiệp vụ phiên chơi (bảng hoa_don, ct_hoa_don,
 * đồng bộ trạng thái ban_bia và tồn kho dich_vu).
 */
public class HoaDonDAO {

    /**
     * Lấy danh sách tất cả bàn bi-a (dùng hỗ trợ khi BanBiaDAO chưa có dữ liệu).
     */
    public List<BanBia> layDanhSachBan() throws SQLException {
        List<BanBia> list = new ArrayList<>();
        String sql = "SELECT * FROM ban_bia ORDER BY ma_ban";
        try (Connection c = DBConnect.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                BanBia ban = new BanBia();
                ban.setMaBan(rs.getString("ma_ban"));
                ban.setTenBan(rs.getString("ten_ban"));
                ban.setLoaiBan(rs.getString("loai_ban"));
                ban.setGiaGio(rs.getDouble("gia_gio"));
                ban.setTrangThai(rs.getString("trang_thai"));
                list.add(ban);
            }
        }
        return list;
    }

    /**
     * Lấy danh sách tất cả dịch vụ (dùng hỗ trợ khi DichVuDAO chưa có dữ liệu).
     */
    public List<DichVu> layDanhSachDichVu() throws SQLException {
        List<DichVu> list = new ArrayList<>();
        String sql = "SELECT * FROM dich_vu ORDER BY ma_dv";
        try (Connection c = DBConnect.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                DichVu dv = new DichVu();
                dv.setMaDV(rs.getString("ma_dv"));
                dv.setTenDV(rs.getString("ten_dv"));
                dv.setLoaiDV(rs.getString("loai_dv"));
                dv.setDonGia(rs.getDouble("don_gia"));
                dv.setSoLuongTon(rs.getInt("so_luong_ton"));
                dv.setTrangThai(rs.getString("trang_thai"));
                list.add(dv);
            }
        }
        return list;
    }

    public HoaDon layHoaDonDangMoTheoBan(String maBan) throws SQLException {
        String sql = "SELECT * FROM hoa_don WHERE ma_ban = ? AND trang_thai = 'MO'";
        try (Connection c = DBConnect.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maBan);
            
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()){
                    HoaDon hd = new HoaDon();
                    hd.setMaHD(rs.getInt("ma_hd"));
                    hd.setMaBan(rs.getString("ma_ban"));
                    hd.setTenDN(rs.getString("ten_dn"));

                    Timestamp batDau = rs.getTimestamp("gio_bat_dau");
                    if (batDau != null) {
                        hd.setGioBatDau(batDau.toLocalDateTime());
                    }

                    Timestamp ketThuc = rs.getTimestamp("gio_ket_thuc");
                    if (ketThuc != null) {
                        hd.setGioKetThuc(ketThuc.toLocalDateTime());
                    }

                    hd.setTienBan(rs.getDouble("tien_ban"));
                    hd.setTienDV(rs.getDouble("tien_dv"));
                    hd.setTongTien(rs.getDouble("tong_tien"));
                    hd.setTrangThai(rs.getString("trang_thai"));
                    return hd;
                }
            }
        }
        return null;
    }

    public List<ChiTietHD> layChiTietHoaDon(int maHD) throws SQLException {
        List<ChiTietHD> list = new ArrayList<>();
        String sql = """
                   SELECT ct.ma_hd, ct.ma_dv, dv.ten_dv, ct.so_luong, ct.don_gia
                   FROM dich_vu dv
                   JOIN ct_hoa_don ct ON dv.ma_dv = ct.ma_dv
                   WHERE ct.ma_hd = ?
                   """;
        try (Connection c = DBConnect.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, maHD);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ChiTietHD ct = new ChiTietHD();
                    ct.setMaHD(rs.getInt("ma_hd"));
                    ct.setMaDV(rs.getString("ma_dv"));
                    ct.setTenDV(rs.getString("ten_dv"));
                    ct.setSoLuong(rs.getInt("so_luong"));
                    ct.setDonGia(rs.getDouble("don_gia"));
                    list.add(ct);
                }
            }
        }
        return list;
    }

    public boolean moBan(String maBan, String tenDN) throws SQLException {
        String sqlUpdateBan =
            "UPDATE ban_bia SET trang_thai = 'DANG_CHOI' WHERE ma_ban = ? AND trang_thai = 'TRONG'";
        String sqlInsertHd =
            "INSERT INTO hoa_don (ma_ban, ten_dn, gio_bat_dau, trang_thai) VALUES (?, ?, NOW(), 'MO')";

        Connection c = DBConnect.getConnection();
        try {
            c.setAutoCommit(false); // 1. Bắt đầu transaction

            // 2. Đổi trạng thái bàn
            try (PreparedStatement psBan = c.prepareStatement(sqlUpdateBan)) {
                psBan.setString(1, maBan);
                if (psBan.executeUpdate() == 0) {
                    c.rollback();
                    return false; // Bàn không trống hoặc không tồn tại
                }
            }

            // 3. Tạo hóa đơn MO
            try (PreparedStatement psHd = c.prepareStatement(sqlInsertHd)) {
                psHd.setString(1, maBan);
                psHd.setString(2, tenDN);
                psHd.executeUpdate();
            }

            c.commit(); // 4. Lưu cả 2 thay đổi
            return true;

        } catch (SQLException e) {
            c.rollback(); // Có lỗi -> hủy cả UPDATE lẫn INSERT
            throw e;
        } finally {
            c.setAutoCommit(true); // Trả lại trạng thái mặc định
            c.close();
        }
    }

    public boolean goiDichVu(int maHD, String maDV, int soLuong, double donGia) throws SQLException {
        if (soLuong <= 0 || donGia <= 0) {
            return false;
        }

        // 1. Trừ tồn kho nếu còn hàng và đủ số lượng (tránh âm kho)
        String sqlTruTon = """
            UPDATE dich_vu
            SET so_luong_ton = so_luong_ton - ?
            WHERE ma_dv = ? AND trang_thai = 'CON_HANG' AND so_luong_ton >= ?
            """;

        // 2. Thêm mới hoặc cộng dồn số lượng nếu món đó đã có trong hóa đơn
        String sqlUpsertCT = """
            INSERT INTO ct_hoa_don (ma_hd, ma_dv, so_luong, don_gia)
            VALUES (?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE so_luong = so_luong + VALUES(so_luong)
            """;

        // 3. Cập nhật tien_dv & tong_tien cho hóa đơn đang mở
        String sqlCapNhatHD = """
            UPDATE hoa_don
            SET tien_dv = tien_dv + ?,
                tong_tien = tien_ban + tien_dv
            WHERE ma_hd = ? AND trang_thai = 'MO'
            """;

        Connection c = DBConnect.getConnection();
        try {
            c.setAutoCommit(false);

            // Bước 1: Kiểm tra & trừ tồn kho
            try (PreparedStatement psTon = c.prepareStatement(sqlTruTon)) {
                psTon.setInt(1, soLuong);
                psTon.setString(2, maDV);
                psTon.setInt(3, soLuong);
                if (psTon.executeUpdate() == 0) {
                    c.rollback();
                    return false; // Không đủ tồn kho, ngừng bán hoặc sai maDV
                }
            }

            // Bước 2: Cập nhật hóa đơn (kiểm tra luôn hóa đơn có đang MO không)
            double thanhTien = soLuong * donGia;
            try (PreparedStatement psHD = c.prepareStatement(sqlCapNhatHD)) {
                psHD.setDouble(1, thanhTien);
                psHD.setInt(2, maHD);
                if (psHD.executeUpdate() == 0) {
                    c.rollback();
                    return false; // Hóa đơn không tồn tại hoặc đã thanh toán
                }
            }

            // Bước 3: Thêm/cộng dồn vào ct_hoa_don
            try (PreparedStatement psCT = c.prepareStatement(sqlUpsertCT)) {
                psCT.setInt(1, maHD);
                psCT.setString(2, maDV);
                psCT.setInt(3, soLuong);
                psCT.setDouble(4, donGia);
                psCT.executeUpdate();
            }

            c.commit();
            return true;

        } catch (SQLException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(true);
            c.close();
        }
    }

    public boolean xoaMon(int maHD, String maDV, int soLuongHoanLai) throws SQLException {
        if (soLuongHoanLai <= 0) {
            return false;
        }

        // 1. Lấy đơn giá của món trong hóa đơn (đồng thời kiểm tra hóa đơn còn MO không)
        String sqlLayCT = """
            SELECT ct.don_gia, ct.so_luong
            FROM ct_hoa_don ct
            INNER JOIN hoa_don hd ON ct.ma_hd = hd.ma_hd
            WHERE ct.ma_hd = ? AND ct.ma_dv = ? AND hd.trang_thai = 'MO'
            """;

        // 2. Xóa dòng dịch vụ khỏi ct_hoa_don
        String sqlXoaCT = "DELETE FROM ct_hoa_don WHERE ma_hd = ? AND ma_dv = ?";

        // 3. Cộng hoàn lại tồn kho trong dich_vu
        String sqlHoanTon = "UPDATE dich_vu SET so_luong_ton = so_luong_ton + ? WHERE ma_dv = ?";

        // 4. Cập nhật lại tien_dv & tong_tien trên hoa_don
        String sqlCapNhatHD = """
            UPDATE hoa_don
            SET tien_dv = GREATEST(0, tien_dv - ?),
                tong_tien = tien_ban + tien_dv
            WHERE ma_hd = ? AND trang_thai = 'MO'
            """;

        Connection c = DBConnect.getConnection();
        try {
            c.setAutoCommit(false);

            double donGia;
            int soLuongTrongHD;

            // Bước 1: Lấy thông tin món cần xóa
            try (PreparedStatement psLay = c.prepareStatement(sqlLayCT)) {
                psLay.setInt(1, maHD);
                psLay.setString(2, maDV);
                try (ResultSet rs = psLay.executeQuery()) {
                    if (!rs.next()) {
                        c.rollback();
                        return false; // Không thấy món hoặc hóa đơn đã thanh toán
                    }
                    donGia = rs.getDouble("don_gia");
                    soLuongTrongHD = rs.getInt("so_luong");
                }
            }

            // Bước 2: Xóa khỏi ct_hoa_don
            try (PreparedStatement psXoa = c.prepareStatement(sqlXoaCT)) {
                psXoa.setInt(1, maHD);
                psXoa.setString(2, maDV);
                if (psXoa.executeUpdate() == 0) {
                    c.rollback();
                    return false;
                }
            }

            // Bước 3: Hoàn lại tồn kho
            try (PreparedStatement psHoan = c.prepareStatement(sqlHoanTon)) {
                psHoan.setInt(1, soLuongHoanLai);
                psHoan.setString(2, maDV);
                psHoan.executeUpdate();
            }

            // Bước 4: Trừ tiền dịch vụ tương ứng trên hóa đơn
            double tienTru = donGia * soLuongTrongHD;
            try (PreparedStatement psHD = c.prepareStatement(sqlCapNhatHD)) {
                psHD.setDouble(1, tienTru);
                psHD.setInt(2, maHD);
                psHD.executeUpdate();
            }

            c.commit();
            return true;

        } catch (SQLException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(true);
            c.close();
        }
    }

    public boolean thanhToan(int maHD, String maBan, double tienBan, double tienDV) throws SQLException {
        if (tienBan < 0 || tienDV < 0) {
            return false;
        }

        double tongTien = tienBan + tienDV;

        // 1. Chốt giờ kết thúc, tiền và đổi trạng thái hóa đơn sang DA_THANH_TOAN
        String sqlCapNhatHD = """
            UPDATE hoa_don
            SET gio_ket_thuc = NOW(),
                tien_ban = ?,
                tien_dv = ?,
                tong_tien = ?,
                trang_thai = 'DA_THANH_TOAN'
            WHERE ma_hd = ? AND ma_ban = ? AND trang_thai = 'MO'
            """;

        // 2. Trả bàn về trạng thái TRONG
        String sqlCapNhatBan = """
            UPDATE ban_bia
            SET trang_thai = 'TRONG'
            WHERE ma_ban = ? AND trang_thai = 'DANG_CHOI'
            """;

        Connection c = DBConnect.getConnection();
        try {
            c.setAutoCommit(false);

            // Bước 1: Cập nhật hóa đơn
            try (PreparedStatement psHD = c.prepareStatement(sqlCapNhatHD)) {
                psHD.setDouble(1, tienBan);
                psHD.setDouble(2, tienDV);
                psHD.setDouble(3, tongTien);
                psHD.setInt(4, maHD);
                psHD.setString(5, maBan);
                if (psHD.executeUpdate() == 0) {
                    c.rollback();
                    return false; // Hóa đơn không tồn tại, sai bàn hoặc đã thanh toán
                }
            }

            // Bước 2: Giải phóng bàn
            try (PreparedStatement psBan = c.prepareStatement(sqlCapNhatBan)) {
                psBan.setString(1, maBan);
                if (psBan.executeUpdate() == 0) {
                    c.rollback();
                    return false; // Bàn không ở trạng thái DANG_CHOI
                }
            }

            c.commit();
            return true;

        } catch (SQLException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(true);
            c.close();
        }
    }
}
