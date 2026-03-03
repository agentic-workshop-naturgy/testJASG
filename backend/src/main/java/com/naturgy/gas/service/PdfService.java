package com.naturgy.gas.service;

import com.naturgy.gas.model.Invoice;
import com.naturgy.gas.model.InvoiceLine;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;

@Service
public class PdfService {

    private static final float MARGIN = 50f;
    private static final float PAGE_WIDTH = PDRectangle.A4.getWidth();
    private static final float PAGE_HEIGHT = PDRectangle.A4.getHeight();

    public byte[] generateInvoicePdf(Invoice invoice) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);

            PDType1Font fontBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font fontRegular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                float y = PAGE_HEIGHT - MARGIN;

                // Header
                y = drawText(cs, fontBold, 16, MARGIN, y, "FACTURA DE GAS");
                y -= 10;
                y = drawLine(cs, y);
                y -= 5;

                // Invoice metadata
                y = drawLabelValue(cs, fontBold, fontRegular, MARGIN, y, "Nº Factura:", invoice.getNumeroFactura());
                y = drawLabelValue(cs, fontBold, fontRegular, MARGIN, y, "CUPS:", invoice.getCups());
                y = drawLabelValue(cs, fontBold, fontRegular, MARGIN, y, "Período:", invoice.getPeriodoInicio() + " / " + invoice.getPeriodoFin());
                y = drawLabelValue(cs, fontBold, fontRegular, MARGIN, y, "Fecha emisión:", invoice.getFechaEmision().toString());
                y -= 10;
                y = drawLine(cs, y);
                y -= 10;

                // Lines header
                y = drawText(cs, fontBold, 11, MARGIN, y, "DESGLOSE");
                y -= 5;

                // Column headers
                float col1 = MARGIN;
                float col2 = MARGIN + 180;
                float col3 = MARGIN + 320;
                float col4 = MARGIN + 400;

                y = drawRowCols(cs, fontBold, 10, y, col1, col2, col3, col4,
                    "Concepto", "Cantidad", "Precio unit.", "Importe");
                y -= 2;
                y = drawLine(cs, y);

                for (InvoiceLine line : invoice.getLines()) {
                    String cantidad = formatBigDecimal(line.getCantidad());
                    String precio = formatBigDecimal(line.getPrecioUnitario()) + " EUR";
                    String importe = formatBigDecimal(line.getImporte()) + " EUR";
                    y = drawRowCols(cs, fontRegular, 10, y, col1, col2, col3, col4,
                        line.getDescripcion(), cantidad, precio, importe);
                }

                y -= 5;
                y = drawLine(cs, y);
                y -= 5;

                // Totals
                float labelX = MARGIN + 300;
                float valueX = MARGIN + 420;
                y = drawTwoCol(cs, fontRegular, fontBold, 11, y, labelX, valueX,
                    "Base imponible:", formatBigDecimal(invoice.getBase()) + " EUR");
                y = drawTwoCol(cs, fontRegular, fontBold, 11, y, labelX, valueX,
                    "IVA:", formatBigDecimal(invoice.getImpuestos()) + " EUR");
                y -= 3;
                y = drawLine(cs, y);
                y = drawTwoCol(cs, fontBold, fontBold, 13, y, labelX, valueX,
                    "TOTAL:", formatBigDecimal(invoice.getTotal()) + " EUR");

                y -= 20;
                y = drawLine(cs, y);
                y = drawText(cs, fontRegular, 8, MARGIN, y - 5,
                    "Este documento es una factura generada automáticamente por el Sistema de Facturación de Gas.");
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            doc.save(baos);
            return baos.toByteArray();
        }
    }

    private float drawText(PDPageContentStream cs, PDType1Font font, float size, float x, float y, String text) throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, y);
        cs.showText(text != null ? text : "");
        cs.endText();
        return y - size - 4;
    }

    private float drawLine(PDPageContentStream cs, float y) throws IOException {
        cs.setLineWidth(0.5f);
        cs.moveTo(MARGIN, y);
        cs.lineTo(PAGE_WIDTH - MARGIN, y);
        cs.stroke();
        return y - 5;
    }

    private float drawLabelValue(PDPageContentStream cs, PDType1Font labelFont, PDType1Font valueFont,
                                  float x, float y, String label, String value) throws IOException {
        cs.beginText();
        cs.setFont(labelFont, 10);
        cs.newLineAtOffset(x, y);
        cs.showText(label);
        cs.setFont(valueFont, 10);
        cs.newLineAtOffset(100, 0);
        cs.showText(value != null ? value : "");
        cs.endText();
        return y - 14;
    }

    private float drawRowCols(PDPageContentStream cs, PDType1Font font, float size, float y,
                               float c1, float c2, float c3, float c4,
                               String v1, String v2, String v3, String v4) throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(c1, y);
        cs.showText(v1 != null ? v1 : "");
        cs.endText();
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(c2, y);
        cs.showText(v2 != null ? v2 : "");
        cs.endText();
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(c3, y);
        cs.showText(v3 != null ? v3 : "");
        cs.endText();
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(c4, y);
        cs.showText(v4 != null ? v4 : "");
        cs.endText();
        return y - size - 4;
    }

    private float drawTwoCol(PDPageContentStream cs, PDType1Font labelFont, PDType1Font valueFont,
                              float size, float y, float labelX, float valueX,
                              String label, String value) throws IOException {
        cs.beginText();
        cs.setFont(labelFont, size);
        cs.newLineAtOffset(labelX, y);
        cs.showText(label != null ? label : "");
        cs.endText();
        cs.beginText();
        cs.setFont(valueFont, size);
        cs.newLineAtOffset(valueX, y);
        cs.showText(value != null ? value : "");
        cs.endText();
        return y - size - 4;
    }

    private String formatBigDecimal(BigDecimal val) {
        if (val == null) return "0.00";
        return val.toPlainString();
    }
}
