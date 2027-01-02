package app.tv5_phienchoi.ui;

import app.tv1_nentang.util.UITheme;
import app.tv3_banbia.dao.BanBiaDAO;
import app.tv3_banbia.model.BanBia;
import app.tv4_dichvu.dao.DichVuDAO;
import app.tv4_dichvu.model.DichVu;
import app.tv5_phienchoi.dao.HoaDonDAO;
import app.tv5_phienchoi.model.ChiTietHD;
import app.tv5_phienchoi.model.HoaDon;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;

/**
 * TV 5: Màn hình Phiên chơi (Sơ đồ bàn + Mở bàn + Gọi món + Thanh toán).
 * Có file PhienChoiForm.form đi kèm để kéo thả trong NetBeans.
 */
public class PhienChoiForm extends javax.swing.JPanel {

    private final HoaDonDAO hoaDonDAO = new HoaDonDAO();
    private final BanBiaDAO banBiaDAO = new BanBiaDAO();
    private final DichVuDAO dichVuDAO = new DichVuDAO();

    private List<BanBia> dsBan = new ArrayList<>();
    private List<DichVu> dsDichVu = new ArrayList<>();
    private List<ChiTietHD> dsChiTiet = new ArrayList<>();

    private BanBia banDangChon = null;
    private HoaDon hoaDonHienTai = null;
    private String tenDNHienTai = "nv01"; // Mặc định dùng tài khoản mẫu khi chạy test riêng

    public PhienChoiForm() {
        initComponents();
        UITheme.styleTable(tblChiTiet);
        // Cho phép chọn số lượng từ 1 đến 99, mặc định là 1
        spnSoLuong.setModel(new SpinnerNumberModel(1, 1, 99, 1));
        taiDuLieu();
    }

    public PhienChoiForm(String tenDNHienTai) {
        this();
        setTenDNHienTai(tenDNHienTai);
    }

    public void setTenDNHienTai(String tenDNHienTai) {
        if (tenDNHienTai != null && !tenDNHienTai.isBlank()) {
            this.tenDNHienTai = tenDNHienTai;
        }
    }

    /**
     * Tải lại danh sách bàn và danh sách dịch vụ từ CSDL.
     */
    private void taiDuLieu() {
        String maBanCu = (banDangChon != null) ? banDangChon.getMaBan() : null;

        try {
            // 1. Lấy danh sách bàn (ưu tiên BanBiaDAO, nếu chưa có code thì dùng HoaDonDAO)
            dsBan = banBiaDAO.layTatCa();
            if (dsBan.isEmpty()) {
                dsBan = hoaDonDAO.layDanhSachBan();
            }

            // 2. Lấy danh sách dịch vụ (ưu tiên DichVuDAO, nếu chưa có code thì dùng HoaDonDAO)
            List<DichVu> tatCaDV = dichVuDAO.layTatCa();
            if (tatCaDV.isEmpty()) {
                tatCaDV = hoaDonDAO.layDanhSachDichVu();
            }

            // Chỉ đưa các món đang CON_HANG vào combobox
            dsDichVu = new ArrayList<>();
            DefaultComboBoxModel<String> modelDV = new DefaultComboBoxModel<>();
            for (DichVu dv : tatCaDV) {
                if (UITheme.DV_CON_HANG.equals(dv.getTrangThai())) {
                    dsDichVu.add(dv);
                    String hienThi = dv.getTenDV() + " - " + formatTien(dv.getDonGia())
                            + " (Còn: " + dv.getSoLuongTon() + ")";
                    modelDV.addElement(hienThi);
                }
            }
            cboDichVu.setModel(modelDV);

            // 3. Nếu trước đó đang chọn 1 bàn thì chọn lại bàn đó để cập nhật thông tin
            BanBia banTimThay = null;
            if (maBanCu != null) {
                for (BanBia b : dsBan) {
                    if (b.getMaBan().equals(maBanCu)) {
                        banTimThay = b;
                        break;
                    }
                }
            }

            if (banTimThay != null) {
                chonBan(banTimThay);
            } else {
                xoaThongTinBan();
                veSoDoBan();
                capNhatTrangThaiNut();
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi tải dữ liệu từ CSDL: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Vẽ lại các nút bàn trong pnlSoDoBan theo danh sách dsBan.
     */
    private void veSoDoBan() {
        pnlSoDoBan.removeAll();
        pnlSoDoBan.setLayout(new GridLayout(0, 3, 10, 10));

        for (BanBia ban : dsBan) {
            String text = "<html><center>" + ban.getTenBan()
                    + "<br>(" + doiTenTrangThai(ban.getTrangThai()) + ")</center></html>";
            JButton btn = new JButton(text);
            btn.setFont(UITheme.FONT_BUTTON);
            btn.setForeground(Color.WHITE);
            btn.setBackground(layMauTrangThai(ban.getTrangThai()));
            btn.setFocusPainted(false);
            btn.setOpaque(true);
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            // Đánh dấu viền đậm cho bàn đang được chọn
            if (banDangChon != null && ban.getMaBan().equals(banDangChon.getMaBan())) {
                btn.setBorder(BorderFactory.createLineBorder(UITheme.COLOR_TEXT, 3));
            } else {
                btn.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            }

            btn.addActionListener(e -> chonBan(ban));
            pnlSoDoBan.add(btn);
        }

        pnlSoDoBan.revalidate();
        pnlSoDoBan.repaint();
    }

    /**
     * Xử lý khi người dùng bấm chọn 1 bàn trên sơ đồ.
     */
    private void chonBan(BanBia ban) {
        banDangChon = ban;
        lblBanDangChon.setText(ban.getTenBan() + " (" + ban.getLoaiBan() + ")");
        lblTrangThaiBan.setText(doiTenTrangThai(ban.getTrangThai()));
        lblGiaGio.setText(formatTien(ban.getGiaGio()));

        if (UITheme.BAN_DANG_CHOI.equals(ban.getTrangThai())) {
            try {
                hoaDonHienTai = hoaDonDAO.layHoaDonDangMoTheoBan(ban.getMaBan());
                if (hoaDonHienTai != null) {
                    lblGioBatDau.setText(formatNgayGio(hoaDonHienTai.getGioBatDau()));
                    dsChiTiet = hoaDonDAO.layChiTietHoaDon(hoaDonHienTai.getMaHD());
                    doDuLieuBangChiTiet();
                    capNhatTongTien();
                } else {
                    lblGioBatDau.setText("-");
                    xoaBangVaTien();
                }
            } catch (SQLException e) {
                JOptionPane.showMessageDialog(this,
                        "Lỗi tải thông tin phiên chơi: " + e.getMessage(),
                        "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        } else {
            hoaDonHienTai = null;
            lblGioBatDau.setText("-");
            xoaBangVaTien();
        }

        veSoDoBan();
        capNhatTrangThaiNut();
    }

    /**
     * Đổ danh sách món đã gọi (dsChiTiet) lên bảng tblChiTiet.
     */
    private void doDuLieuBangChiTiet() {
        DefaultTableModel model = (DefaultTableModel) tblChiTiet.getModel();
        model.setRowCount(0);

        for (ChiTietHD ct : dsChiTiet) {
            double thanhTien = ct.getSoLuong() * ct.getDonGia();
            model.addRow(new Object[]{
                ct.getMaDV(),
                ct.getTenDV(),
                ct.getSoLuong(),
                formatTien(ct.getDonGia()),
                formatTien(thanhTien)
            });
        }
    }

    /**
     * Tính và hiển thị tiền bàn, tiền dịch vụ và tổng cộng.
     */
    private void capNhatTongTien() {
        if (banDangChon == null || hoaDonHienTai == null) {
            lblTienBan.setText("0 đ");
            lblTienDV.setText("0 đ");
            lblTongTien.setText("0 đ");
            return;
        }

        double tienBan = tinhTienBan(hoaDonHienTai.getGioBatDau(), banDangChon.getGiaGio());
        double tienDV = tinhTienDichVu();
        double tongTien = tienBan + tienDV;

        lblTienBan.setText(formatTien(tienBan));
        lblTienDV.setText(formatTien(tienDV));
        lblTongTien.setText(formatTien(tongTien));
    }

    private double tinhTienBan(LocalDateTime gioBatDau, double giaGio) {
        if (gioBatDau == null) {
            return 0;
        }
        long soPhut = Duration.between(gioBatDau, LocalDateTime.now()).toMinutes();
        if (soPhut < 1) {
            soPhut = 1; // Tối thiểu tính 1 phút
        }
        return Math.round((soPhut / 60.0) * giaGio);
    }

    private double tinhTienDichVu() {
        double tong = 0;
        for (ChiTietHD ct : dsChiTiet) {
            tong += ct.getSoLuong() * ct.getDonGia();
        }
        return tong;
    }

    private void xoaThongTinBan() {
        banDangChon = null;
        hoaDonHienTai = null;
        lblBanDangChon.setText("(Chưa chọn bàn)");
        lblTrangThaiBan.setText("-");
        lblGioBatDau.setText("-");
        lblGiaGio.setText("-");
        xoaBangVaTien();
    }

    private void xoaBangVaTien() {
        dsChiTiet = new ArrayList<>();
        DefaultTableModel model = (DefaultTableModel) tblChiTiet.getModel();
        model.setRowCount(0);
        lblTienBan.setText("0 đ");
        lblTienDV.setText("0 đ");
        lblTongTien.setText("0 đ");
    }

    /**
     * Bật/tắt các nút bấm tùy theo trạng thái của bàn đang chọn.
     */
    private void capNhatTrangThaiNut() {
        if (banDangChon == null) {
            btnMoBan.setEnabled(false);
            btnThanhToan.setEnabled(false);
            btnThemMon.setEnabled(false);
            btnXoaMon.setEnabled(false);
            return;
        }

        boolean laTrong = UITheme.BAN_TRONG.equals(banDangChon.getTrangThai());
        boolean laDangChoi = UITheme.BAN_DANG_CHOI.equals(banDangChon.getTrangThai()) && hoaDonHienTai != null;

        btnMoBan.setEnabled(laTrong);
        btnThanhToan.setEnabled(laDangChoi);
        btnThemMon.setEnabled(laDangChoi);
        btnXoaMon.setEnabled(laDangChoi);
    }

    private Color layMauTrangThai(String trangThai) {
        if (UITheme.BAN_TRONG.equals(trangThai)) {
            return UITheme.COLOR_BAN_TRONG;
        }
        if (UITheme.BAN_DANG_CHOI.equals(trangThai)) {
            return UITheme.COLOR_BAN_DANG_CHOI;
        }
        return UITheme.COLOR_BAN_BAO_TRI;
    }

    private String doiTenTrangThai(String trangThai) {
        if (UITheme.BAN_TRONG.equals(trangThai)) {
            return "Trống";
        }
        if (UITheme.BAN_DANG_CHOI.equals(trangThai)) {
            return "Đang chơi";
        }
        if (UITheme.BAN_BAO_TRI.equals(trangThai)) {
            return "Bảo trì";
        }
        return trangThai;
    }

    private String formatTien(double soTien) {
        return String.format("%,.0f đ", soTien);
    }

    private String formatNgayGio(LocalDateTime thoiGian) {
        if (thoiGian == null) {
            return "-";
        }
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        return thoiGian.format(fmt);
    }

    private void xuLyThemMon() {
        if (banDangChon == null || hoaDonHienTai == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn bàn đang chơi!");
            return;
        }
        int idx = cboDichVu.getSelectedIndex();
        if (idx < 0 || idx >= dsDichVu.size()) {
            JOptionPane.showMessageDialog(this, "Chưa có dịch vụ để chọn!");
            return;
        }

        DichVu dv = dsDichVu.get(idx);
        int soLuong = (int) spnSoLuong.getValue();

        if (soLuong <= 0) {
            JOptionPane.showMessageDialog(this, "Số lượng phải lớn hơn 0!");
            return;
        }
        if (soLuong > dv.getSoLuongTon()) {
            JOptionPane.showMessageDialog(this,
                    "Không đủ tồn kho! " + dv.getTenDV() + " chỉ còn " + dv.getSoLuongTon() + ".",
                    "Cảnh báo", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            boolean ok = hoaDonDAO.goiDichVu(hoaDonHienTai.getMaHD(), dv.getMaDV(), soLuong, dv.getDonGia());
            if (ok) {
                spnSoLuong.setValue(1);
                taiDuLieu();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Không thể thêm món (hết hàng hoặc hóa đơn đã đóng)!",
                        "Thông báo", JOptionPane.WARNING_MESSAGE);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi khi gọi dịch vụ: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void xuLyXoaMon() {
        if (hoaDonHienTai == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn bàn đang chơi!");
            return;
        }
        int row = tblChiTiet.getSelectedRow();
        if (row < 0 || row >= dsChiTiet.size()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn 1 món trong bảng để xóa!");
            return;
        }

        ChiTietHD ct = dsChiTiet.get(row);
        int chon = JOptionPane.showConfirmDialog(this,
                "Bạn có chắc muốn xóa món \"" + ct.getTenDV() + "\" (SL: " + ct.getSoLuong() + ")?",
                "Xác nhận xóa món", JOptionPane.YES_NO_OPTION);
        if (chon != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            boolean ok = hoaDonDAO.xoaMon(hoaDonHienTai.getMaHD(), ct.getMaDV(), ct.getSoLuong());
            if (ok) {
                taiDuLieu();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Không thể xóa món!", "Thông báo", JOptionPane.WARNING_MESSAGE);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi khi xóa món: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void xuLyMoBan() {
        if (banDangChon == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn 1 bàn trống để mở!");
            return;
        }
        if (!UITheme.BAN_TRONG.equals(banDangChon.getTrangThai())) {
            JOptionPane.showMessageDialog(this, "Chỉ có thể mở bàn đang ở trạng thái Trống!");
            return;
        }

        try {
            boolean ok = hoaDonDAO.moBan(banDangChon.getMaBan(), tenDNHienTai);
            if (ok) {
                JOptionPane.showMessageDialog(this, "Mở " + banDangChon.getTenBan() + " thành công!");
                taiDuLieu();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Không thể mở bàn (bàn không còn trống)!",
                        "Thông báo", JOptionPane.WARNING_MESSAGE);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi khi mở bàn: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void xuLyThanhToan() {
        if (banDangChon == null || hoaDonHienTai == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn bàn đang chơi để thanh toán!");
            return;
        }

        LocalDateTime gioKetThuc = LocalDateTime.now();
        long soPhut = Duration.between(hoaDonHienTai.getGioBatDau(), gioKetThuc).toMinutes();
        if (soPhut < 1) {
            soPhut = 1;
        }
        double tienBan = Math.round((soPhut / 60.0) * banDangChon.getGiaGio());
        double tienDV = tinhTienDichVu();
        double tongTien = tienBan + tienDV;

        String tomTat = "Bàn: " + banDangChon.getTenBan() + "\n"
                + "Giờ bắt đầu: " + formatNgayGio(hoaDonHienTai.getGioBatDau()) + "\n"
                + "Giờ kết thúc: " + formatNgayGio(gioKetThuc) + "\n"
                + "Thời gian chơi: " + soPhut + " phút\n"
                + "Tiền bàn: " + formatTien(tienBan) + "\n"
                + "Tiền dịch vụ: " + formatTien(tienDV) + "\n"
                + "---------------------------\n"
                + "TỔNG CỘNG: " + formatTien(tongTien);

        int chon = JOptionPane.showConfirmDialog(this,
                tomTat + "\n\nXác nhận thanh toán?",
                "Xác nhận thanh toán", JOptionPane.YES_NO_OPTION);
        if (chon != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            boolean ok = hoaDonDAO.thanhToan(hoaDonHienTai.getMaHD(), banDangChon.getMaBan(), tienBan, tienDV);
            if (ok) {
                JOptionPane.showMessageDialog(this,
                        "THANH TOÁN THÀNH CÔNG!\n\n" + tomTat,
                        "Hóa đơn thanh toán", JOptionPane.INFORMATION_MESSAGE);
                taiDuLieu();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Thanh toán thất bại (hóa đơn có thể đã được thanh toán)!",
                        "Thông báo", JOptionPane.WARNING_MESSAGE);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Lỗi khi thanh toán: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlHeader = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        btnTaiLai = new javax.swing.JButton();
        splitMain = new javax.swing.JSplitPane();
        pnlLeft = new javax.swing.JPanel();
        pnlSoDoBan = new javax.swing.JPanel();
        btnBan01 = new javax.swing.JButton();
        btnBan02 = new javax.swing.JButton();
        btnBan03 = new javax.swing.JButton();
        btnBan04 = new javax.swing.JButton();
        btnBan05 = new javax.swing.JButton();
        btnBan06 = new javax.swing.JButton();
        pnlLegend = new javax.swing.JPanel();
        lblLegendTrong = new javax.swing.JLabel();
        lblLegendChoi = new javax.swing.JLabel();
        lblLegendBaoTri = new javax.swing.JLabel();
        pnlRight = new javax.swing.JPanel();
        pnlRightTop = new javax.swing.JPanel();
        pnlInfo = new javax.swing.JPanel();
        lblBanLabel = new javax.swing.JLabel();
        lblBanDangChon = new javax.swing.JLabel();
        lblTrangThaiLabel = new javax.swing.JLabel();
        lblTrangThaiBan = new javax.swing.JLabel();
        lblGioLabel = new javax.swing.JLabel();
        lblGioBatDau = new javax.swing.JLabel();
        lblGiaLabel = new javax.swing.JLabel();
        lblGiaGio = new javax.swing.JLabel();
        pnlOrder = new javax.swing.JPanel();
        lblMon = new javax.swing.JLabel();
        cboDichVu = new javax.swing.JComboBox<>();
        lblSL = new javax.swing.JLabel();
        spnSoLuong = new javax.swing.JSpinner();
        btnThemMon = new javax.swing.JButton();
        btnXoaMon = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblChiTiet = new javax.swing.JTable();
        pnlBottom = new javax.swing.JPanel();
        pnlMoney = new javax.swing.JPanel();
        lblTienBanLabel = new javax.swing.JLabel();
        lblTienBan = new javax.swing.JLabel();
        lblTienDVLabel = new javax.swing.JLabel();
        lblTienDV = new javax.swing.JLabel();
        lblTongTienLabel = new javax.swing.JLabel();
        lblTongTien = new javax.swing.JLabel();
        pnlActions = new javax.swing.JPanel();
        btnMoBan = new javax.swing.JButton();
        btnThanhToan = new javax.swing.JButton();

        setBackground(new java.awt.Color(248, 250, 252));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 18, 14, 18));
        setLayout(new java.awt.BorderLayout(0, 10));

        pnlHeader.setOpaque(false);
        pnlHeader.setLayout(new java.awt.BorderLayout());

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(20, 83, 45));
        lblTitle.setText("Phiên chơi & Thanh toán");
        pnlHeader.add(lblTitle, java.awt.BorderLayout.WEST);

        btnTaiLai.setBackground(new java.awt.Color(100, 116, 139));
        btnTaiLai.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnTaiLai.setForeground(new java.awt.Color(255, 255, 255));
        btnTaiLai.setText("Tải lại sơ đồ");
        btnTaiLai.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnTaiLaiActionPerformed(evt);
            }
        });
        pnlHeader.add(btnTaiLai, java.awt.BorderLayout.EAST);

        add(pnlHeader, java.awt.BorderLayout.NORTH);

        splitMain.setDividerSize(6);
        splitMain.setResizeWeight(0.45);

        pnlLeft.setBackground(new java.awt.Color(255, 255, 255));
        pnlLeft.setBorder(javax.swing.BorderFactory.createTitledBorder("Sơ đồ bàn"));
        pnlLeft.setLayout(new java.awt.BorderLayout(0, 8));

        pnlSoDoBan.setBackground(new java.awt.Color(255, 255, 255));
        pnlSoDoBan.setLayout(new java.awt.GridLayout(2, 3, 10, 10));

        btnBan01.setBackground(new java.awt.Color(239, 68, 68));
        btnBan01.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnBan01.setForeground(new java.awt.Color(255, 255, 255));
        btnBan01.setText("Bàn 01 (Đang chơi)");
        pnlSoDoBan.add(btnBan01);

        btnBan02.setBackground(new java.awt.Color(34, 197, 94));
        btnBan02.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnBan02.setForeground(new java.awt.Color(255, 255, 255));
        btnBan02.setText("Bàn 02 (Trống)");
        pnlSoDoBan.add(btnBan02);

        btnBan03.setBackground(new java.awt.Color(34, 197, 94));
        btnBan03.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnBan03.setForeground(new java.awt.Color(255, 255, 255));
        btnBan03.setText("Bàn 03 (Trống)");
        pnlSoDoBan.add(btnBan03);

        btnBan04.setBackground(new java.awt.Color(34, 197, 94));
        btnBan04.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnBan04.setForeground(new java.awt.Color(255, 255, 255));
        btnBan04.setText("Bàn 04 (Trống)");
        pnlSoDoBan.add(btnBan04);

        btnBan05.setBackground(new java.awt.Color(148, 163, 184));
        btnBan05.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnBan05.setForeground(new java.awt.Color(255, 255, 255));
        btnBan05.setText("Bàn 05 (Bảo trì)");
        pnlSoDoBan.add(btnBan05);

        btnBan06.setBackground(new java.awt.Color(34, 197, 94));
        btnBan06.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnBan06.setForeground(new java.awt.Color(255, 255, 255));
        btnBan06.setText("Bàn 06 (VIP)");
        pnlSoDoBan.add(btnBan06);

        pnlLeft.add(pnlSoDoBan, java.awt.BorderLayout.CENTER);

        pnlLegend.setBackground(new java.awt.Color(255, 255, 255));
        pnlLegend.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 14, 5));

        lblLegendTrong.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblLegendTrong.setForeground(new java.awt.Color(34, 197, 94));
        lblLegendTrong.setText("■ Trống");
        pnlLegend.add(lblLegendTrong);

        lblLegendChoi.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblLegendChoi.setForeground(new java.awt.Color(239, 68, 68));
        lblLegendChoi.setText("■ Đang chơi");
        pnlLegend.add(lblLegendChoi);

        lblLegendBaoTri.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblLegendBaoTri.setForeground(new java.awt.Color(148, 163, 184));
        lblLegendBaoTri.setText("■ Bảo trì");
        pnlLegend.add(lblLegendBaoTri);

        pnlLeft.add(pnlLegend, java.awt.BorderLayout.SOUTH);

        splitMain.setLeftComponent(pnlLeft);

        pnlRight.setOpaque(false);
        pnlRight.setLayout(new java.awt.BorderLayout(0, 8));

        pnlRightTop.setOpaque(false);
        pnlRightTop.setLayout(new java.awt.BorderLayout(0, 6));

        pnlInfo.setBackground(new java.awt.Color(255, 255, 255));
        pnlInfo.setBorder(javax.swing.BorderFactory.createTitledBorder("Thông tin bàn đang chọn"));
        pnlInfo.setLayout(new java.awt.GridLayout(2, 4, 8, 6));

        lblBanLabel.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblBanLabel.setText("Bàn:");
        pnlInfo.add(lblBanLabel);

        lblBanDangChon.setText("(Chưa chọn bàn)");
        pnlInfo.add(lblBanDangChon);

        lblTrangThaiLabel.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblTrangThaiLabel.setText("Trạng thái:");
        pnlInfo.add(lblTrangThaiLabel);

        lblTrangThaiBan.setText("-");
        pnlInfo.add(lblTrangThaiBan);

        lblGioLabel.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblGioLabel.setText("Giờ bắt đầu:");
        pnlInfo.add(lblGioLabel);

        lblGioBatDau.setText("-");
        pnlInfo.add(lblGioBatDau);

        lblGiaLabel.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblGiaLabel.setText("Giá / giờ:");
        pnlInfo.add(lblGiaLabel);

        lblGiaGio.setText("-");
        pnlInfo.add(lblGiaGio);

        pnlRightTop.add(pnlInfo, java.awt.BorderLayout.NORTH);

        pnlOrder.setBackground(new java.awt.Color(255, 255, 255));
        pnlOrder.setBorder(javax.swing.BorderFactory.createTitledBorder("Gọi dịch vụ / Menu"));
        pnlOrder.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 5));

        lblMon.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblMon.setText("Món:");
        pnlOrder.add(lblMon);

        cboDichVu.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "(TODO: Nạp từ DichVuDAO)" }));
        pnlOrder.add(cboDichVu);

        lblSL.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblSL.setText("SL:");
        pnlOrder.add(lblSL);
        pnlOrder.add(spnSoLuong);

        btnThemMon.setBackground(new java.awt.Color(22, 163, 74));
        btnThemMon.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnThemMon.setForeground(new java.awt.Color(255, 255, 255));
        btnThemMon.setText("Thêm món");
        btnThemMon.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnThemMonActionPerformed(evt);
            }
        });
        pnlOrder.add(btnThemMon);

        btnXoaMon.setBackground(new java.awt.Color(100, 116, 139));
        btnXoaMon.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnXoaMon.setForeground(new java.awt.Color(255, 255, 255));
        btnXoaMon.setText("Xóa món");
        btnXoaMon.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnXoaMonActionPerformed(evt);
            }
        });
        pnlOrder.add(btnXoaMon);

        pnlRightTop.add(pnlOrder, java.awt.BorderLayout.SOUTH);

        pnlRight.add(pnlRightTop, java.awt.BorderLayout.NORTH);

        tblChiTiet.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        tblChiTiet.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Mã DV", "Tên dịch vụ", "SL", "Đơn giá", "Thành tiền"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblChiTiet.setRowHeight(28);
        jScrollPane1.setViewportView(tblChiTiet);

        pnlRight.add(jScrollPane1, java.awt.BorderLayout.CENTER);

        pnlBottom.setBackground(new java.awt.Color(255, 255, 255));
        pnlBottom.setBorder(javax.swing.BorderFactory.createTitledBorder("Tổng kết thanh toán"));
        pnlBottom.setLayout(new java.awt.BorderLayout(0, 6));

        pnlMoney.setBackground(new java.awt.Color(255, 255, 255));
        pnlMoney.setLayout(new java.awt.GridLayout(3, 2, 8, 4));

        lblTienBanLabel.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblTienBanLabel.setText("Tiền bàn (tạm tính):");
        pnlMoney.add(lblTienBanLabel);

        lblTienBan.setText("0 đ");
        pnlMoney.add(lblTienBan);

        lblTienDVLabel.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblTienDVLabel.setText("Tiền dịch vụ:");
        pnlMoney.add(lblTienDVLabel);

        lblTienDV.setText("0 đ");
        pnlMoney.add(lblTienDV);

        lblTongTienLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblTongTienLabel.setText("TỔNG CỘNG:");
        pnlMoney.add(lblTongTienLabel);

        lblTongTien.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblTongTien.setForeground(new java.awt.Color(220, 38, 38));
        lblTongTien.setText("0 đ");
        pnlMoney.add(lblTongTien);

        pnlBottom.add(pnlMoney, java.awt.BorderLayout.CENTER);

        pnlActions.setBackground(new java.awt.Color(255, 255, 255));
        pnlActions.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 10, 5));

        btnMoBan.setBackground(new java.awt.Color(22, 163, 74));
        btnMoBan.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnMoBan.setForeground(new java.awt.Color(255, 255, 255));
        btnMoBan.setText("Mở bàn");
        btnMoBan.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnMoBanActionPerformed(evt);
            }
        });
        pnlActions.add(btnMoBan);

        btnThanhToan.setBackground(new java.awt.Color(220, 38, 38));
        btnThanhToan.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnThanhToan.setForeground(new java.awt.Color(255, 255, 255));
        btnThanhToan.setText("Thanh toán");
        btnThanhToan.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnThanhToanActionPerformed(evt);
            }
        });
        pnlActions.add(btnThanhToan);

        pnlBottom.add(pnlActions, java.awt.BorderLayout.SOUTH);

        pnlRight.add(pnlBottom, java.awt.BorderLayout.SOUTH);

        splitMain.setRightComponent(pnlRight);

        add(splitMain, java.awt.BorderLayout.CENTER);
    }// </editor-fold>//GEN-END:initComponents

    private void btnTaiLaiActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnTaiLaiActionPerformed
        taiDuLieu();
    }//GEN-LAST:event_btnTaiLaiActionPerformed

    private void btnThemMonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnThemMonActionPerformed
        xuLyThemMon();
    }//GEN-LAST:event_btnThemMonActionPerformed

    private void btnXoaMonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnXoaMonActionPerformed
        xuLyXoaMon();
    }//GEN-LAST:event_btnXoaMonActionPerformed

    private void btnMoBanActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnMoBanActionPerformed
        xuLyMoBan();
    }//GEN-LAST:event_btnMoBanActionPerformed

    private void btnThanhToanActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnThanhToanActionPerformed
        xuLyThanhToan();
    }//GEN-LAST:event_btnThanhToanActionPerformed

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(() -> {
            javax.swing.JFrame f = new javax.swing.JFrame("Test - PhienChoiForm (TV 5)");
            f.setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
            f.setSize(1020, 650);
            f.setLocationRelativeTo(null);
            f.setContentPane(new PhienChoiForm());
            f.setVisible(true);
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnBan01;
    private javax.swing.JButton btnBan02;
    private javax.swing.JButton btnBan03;
    private javax.swing.JButton btnBan04;
    private javax.swing.JButton btnBan05;
    private javax.swing.JButton btnBan06;
    private javax.swing.JButton btnMoBan;
    private javax.swing.JButton btnTaiLai;
    private javax.swing.JButton btnThanhToan;
    private javax.swing.JButton btnThemMon;
    private javax.swing.JButton btnXoaMon;
    private javax.swing.JComboBox<String> cboDichVu;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel lblBanDangChon;
    private javax.swing.JLabel lblBanLabel;
    private javax.swing.JLabel lblGiaGio;
    private javax.swing.JLabel lblGiaLabel;
    private javax.swing.JLabel lblGioBatDau;
    private javax.swing.JLabel lblGioLabel;
    private javax.swing.JLabel lblLegendBaoTri;
    private javax.swing.JLabel lblLegendChoi;
    private javax.swing.JLabel lblLegendTrong;
    private javax.swing.JLabel lblMon;
    private javax.swing.JLabel lblSL;
    private javax.swing.JLabel lblTienBan;
    private javax.swing.JLabel lblTienBanLabel;
    private javax.swing.JLabel lblTienDV;
    private javax.swing.JLabel lblTienDVLabel;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblTongTien;
    private javax.swing.JLabel lblTongTienLabel;
    private javax.swing.JLabel lblTrangThaiBan;
    private javax.swing.JLabel lblTrangThaiLabel;
    private javax.swing.JPanel pnlActions;
    private javax.swing.JPanel pnlBottom;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JPanel pnlInfo;
    private javax.swing.JPanel pnlLeft;
    private javax.swing.JPanel pnlMoney;
    private javax.swing.JPanel pnlOrder;
    private javax.swing.JPanel pnlRight;
    private javax.swing.JPanel pnlRightTop;
    private javax.swing.JPanel pnlSoDoBan;
    private javax.swing.JPanel pnlLegend;
    private javax.swing.JSplitPane splitMain;
    private javax.swing.JSpinner spnSoLuong;
    private javax.swing.JTable tblChiTiet;
    // End of variables declaration//GEN-END:variables
}
