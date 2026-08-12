package vn.coopfood.kph.platform.domain.excel;

import java.util.List;

/** Canonical KPH export contract, independent of workbook package metadata. */
public final class ExcelExportContract {

	private static final List<String> LOGICAL_COLUMNS = List.of(
		"STT", "Ngày phát hiện", "SKU/UPC", "Tên hàng", "NCC", "ĐVT", "Số lượng", "Tình trạng",
		"Người phát hiện", "HỦY", "ĐỔI", "XUẤT TRẢ", "KHÁC", "Ngày xử lý", "Ảnh", "Người duyệt");

	public List<String> logicalColumns() {
		return LOGICAL_COLUMNS;
	}

	public String imageColumn(int ordinal) {
		if (ordinal < 1 || ordinal > 3) throw new IllegalArgumentException("image ordinal must be 1..3");
		return String.valueOf((char) ('O' + ordinal - 1));
	}

	public String approverColumn() {
		return "R";
	}

	public String neutralizeFormula(String value) {
		if (value == null) return null;
		String trimmedLeft = value.stripLeading();
		if (!trimmedLeft.isEmpty() && "=+-@".indexOf(trimmedLeft.charAt(0)) >= 0) return "'" + value;
		return value;
	}
}
