package com.ES.tickets.dto.reports;



import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;

@Component
public class TicketReporteExcelExporter {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public byte[] exportar(TicketReporteResponse reporte) {
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()
        ) {
            CellStyle headerStyle = crearEstiloEncabezado(workbook);
            CellStyle decimalStyle = workbook.createCellStyle();
            decimalStyle.setDataFormat(workbook.createDataFormat().getFormat("0.00"));

            crearHojaResumen(workbook, reporte, headerStyle, decimalStyle);
            crearHojaTickets(workbook, reporte, headerStyle, decimalStyle);

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Error al generar el archivo exel");
        }
    }

    public void crearHojaResumen(
            Workbook wb,
            TicketReporteResponse reporte,
            CellStyle headerStyle,
            CellStyle decimalStyle
    ) {
        Sheet sheet = wb.createSheet("Resumen");
        int rowIdx = 0;

        Row titloRow = sheet.createRow(rowIdx++);
        Cell c0 = titloRow.createCell(0);
        c0.setCellValue("INFORMEW PERIÓDICO DE TICKETS");
        c0.setCellStyle(headerStyle);

        agregarFilaKpi(sheet, rowIdx++, "Desde", reporte.desde() != null ? reporte.desde().format(FMT) : "");
        agregarFilaKpi(sheet, rowIdx++, "Hasta", reporte.hasta() != null ? reporte.hasta().format(FMT) : "");
        agregarFilaKpi(sheet, rowIdx++, "Total tickets", reporte.totalTickets());
        agregarFilaKpi(sheet, rowIdx++, "Tickets resueltos/cerrados", reporte.ticketsResueltos());

        Row promRow = sheet.createRow(rowIdx++);
        promRow.createCell(0).setCellValue("Tiempo medio de solución (horas)");
        Cell promVal = promRow.createCell(1);
        if (reporte.tiempoMedioSolucionHoras() != null) {
            promVal.setCellValue(reporte.tiempoMedioSolucionHoras());
            promVal.setCellStyle(decimalStyle);
        } else {
            promVal.setCellValue("N/A");
        }

        rowIdx += 2;

        // Tabla por área
        String[] colsArea = {"ID Área", "Área", "Total Tickets", "Resueltos", "Tiempo Medio (h)"};
        Row headerArea = sheet.createRow(rowIdx++);
        for (int i = 0; i < colsArea.length; i++) {
            Cell cell = headerArea.createCell(i);
            cell.setCellValue(colsArea[i]);
            cell.setCellStyle(headerStyle);
        }

        for (AreaReporteItem area : reporte.porArea()) {
            Row r = sheet.createRow(rowIdx++);
            r.createCell(0).setCellValue(area.areaId() != null ? area.areaId() : 0);
            r.createCell(1).setCellValue(area.areaNombre() != null ? area.areaNombre() : "Sin área");
            r.createCell(2).setCellValue(area.totalTickets());
            r.createCell(3).setCellValue(area.resueltos());

            Cell cHoras = r.createCell(4);
            if (area.tiempoMedioSolucionHoras() != null) {
                cHoras.setCellValue(area.tiempoMedioSolucionHoras());
                cHoras.setCellStyle(decimalStyle);
            } else {
                cHoras.setCellValue("N/A");
            }
        }

        for (int i = 0; i < colsArea.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private void crearHojaTickets(
            Workbook wb,
            TicketReporteResponse reporte,
            CellStyle headerStyle,
            CellStyle decimalStyle
    ) {
        Sheet sheet = wb.createSheet("Tickets");
        String[] cols = {
                "Código", "Título", "Área", "Estado",
                "Creado por", "Solicitante", "Asignado a",
                "Creado en", "Resuelto en", "Duración (horas)"
        };

        Row header = sheet.createRow(0);
        for (int i = 0; i < cols.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(cols[i]);
            cell.setCellStyle(headerStyle);
        }

        int rowIdx = 1;
        for (TicketDurationItem t : reporte.tickets()) {
            Row r = sheet.createRow(rowIdx++);
            r.createCell(0).setCellValue(valorTexto(t.codigo()));
            r.createCell(1).setCellValue(valorTexto(t.titulo()));
            r.createCell(2).setCellValue(valorTexto(t.areaNombre()));
            r.createCell(3).setCellValue(valorTexto(t.estado()));
            r.createCell(4).setCellValue(valorTexto(t.creadoPorNombre()));
            r.createCell(5).setCellValue(valorTexto(t.solicitanteNombre()));
            r.createCell(6).setCellValue(valorTexto(t.asignadoANombre()));
            r.createCell(7).setCellValue(t.createdAt() != null ? t.createdAt().format(FMT) : "");
            r.createCell(8).setCellValue(t.resueltoEn() != null ? t.resueltoEn().format(FMT) : "");

            Cell cDur = r.createCell(9);
            if (t.duracionSolucionHoras() != null) {
                cDur.setCellValue(t.duracionSolucionHoras());
                cDur.setCellStyle(decimalStyle);
            } else {
                cDur.setCellValue("Pendiente");
            }
        }

        for (int i = 0; i < cols.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private CellStyle crearEstiloEncabezado(Workbook wb) {
        Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());

        CellStyle style = wb.createCellStyle();
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private void agregarFilaKpi(Sheet sheet, int rowidx, String etiqueta, Object valor) {
        Row row = sheet.createRow(rowidx);
        row.createCell(0).setCellValue(etiqueta);
        if (valor instanceof Number n) {
            row.createCell(1).setCellValue(n.doubleValue());
        } else {
            row.createCell(1).setCellValue(String.valueOf(valor));
        }
    }

    private String valorTexto(String val) {
        return val != null ? val : "";
    }
}
