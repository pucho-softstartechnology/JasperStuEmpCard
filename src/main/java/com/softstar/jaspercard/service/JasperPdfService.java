package com.softstar.jaspercard.service;

import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import net.sf.jasperreports.pdf.JRPdfExporter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Fills compiled designs and writes them into one PDF. */
@Service
public class JasperPdfService {

    /** One side of one card: the design and what it is filled with. */
    public record Side(JasperReport design, Map<String, Object> parameters) {
    }

    /** The sides as one PDF, in the order given, each on a page of its own. */
    public byte[] render(List<Side> sides) {
        try {
            List<JasperPrint> pages = new ArrayList<>();
            for (Side side : sides) {
                // JasperReports adds entries of its own, so it is given a copy
                pages.add(JasperFillManager.fillReport(side.design(),
                        new HashMap<>(side.parameters()), new JREmptyDataSource()));
            }
            ByteArrayOutputStream pdf = new ByteArrayOutputStream();
            JRPdfExporter exporter = new JRPdfExporter();
            exporter.setExporterInput(SimpleExporterInput.getInstance(pages));
            exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(pdf));
            exporter.exportReport();
            return pdf.toByteArray();
        } catch (JRException e) {
            throw new IllegalStateException("The card PDF could not be made: " + e.getMessage(), e);
        }
    }
}
