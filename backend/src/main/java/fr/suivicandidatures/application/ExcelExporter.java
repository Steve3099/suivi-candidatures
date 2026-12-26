package fr.suivicandidatures.application;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.List;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

/** Écrit des candidatures dans un classeur Excel (.xlsx). */
@Component
public class ExcelExporter {

    private static final String[] HEADERS = {
            "Entreprise", "Poste", "Lieu", "Origine", "Statut", "Envoyée le", "Relance le", "Lien de l'offre", "Notes"};

    /** Largeur des colonnes, en caractères. */
    private static final int[] WIDTHS = {28, 34, 20, 26, 14, 13, 13, 45, 60};

    public byte[] export(List<JobApplication> applications) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Candidatures");
            writeHeader(workbook, sheet);

            CellStyle dateStyle = workbook.createCellStyle();
            dateStyle.setDataFormat(workbook.createDataFormat().getFormat("dd/mm/yyyy"));
            for (JobApplication application : applications) {
                writeRow(sheet.createRow(sheet.getLastRowNum() + 1), application, dateStyle);
            }

            sheet.createFreezePane(0, 1);
            sheet.setAutoFilter(new CellRangeAddress(0, applications.size(), 0, HEADERS.length - 1));
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void writeHeader(XSSFWorkbook workbook, Sheet sheet) {
        Font bold = workbook.createFont();
        bold.setBold(true);
        CellStyle style = workbook.createCellStyle();
        style.setFont(bold);

        Row row = sheet.createRow(0);
        for (int column = 0; column < HEADERS.length; column++) {
            Cell cell = row.createCell(column);
            cell.setCellValue(HEADERS[column]);
            cell.setCellStyle(style);
            sheet.setColumnWidth(column, WIDTHS[column] * 256);
        }
    }

    private static void writeRow(Row row, JobApplication application, CellStyle dateStyle) {
        OfferSource source = application.getSource();
        row.createCell(0).setCellValue(application.getCompany());
        row.createCell(1).setCellValue(application.getPosition());
        row.createCell(2).setCellValue(application.getLocation());
        row.createCell(3).setCellValue(source == null ? null : source.getLabel());
        row.createCell(4).setCellValue(application.getStatus().getLabel());
        writeDate(row.createCell(5), application.getAppliedOn(), dateStyle);
        writeDate(row.createCell(6), application.getFollowUpOn(), dateStyle);
        row.createCell(7).setCellValue(application.getOfferUrl());
        row.createCell(8).setCellValue(application.getNotes());
    }

    /** Une vraie date Excel, et non un texte, pour pouvoir trier et filtrer. */
    private static void writeDate(Cell cell, LocalDate date, CellStyle dateStyle) {
        if (date != null) {
            cell.setCellValue(date);
            cell.setCellStyle(dateStyle);
        }
    }
}
