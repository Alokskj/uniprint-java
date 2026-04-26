package com.uniprint.util;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;

/**
 * Helper class for extracting PDF page count
 * Maps to TypeScript getPdfPageCount.ts
 */
@Component
public class PdfPageCountExtractor {

    /**
     * Get the number of pages in a PDF file
     * @param filePath Path to the PDF file
     * @return Number of pages
     */
    public int getPageCount(String filePath) {
        try {
            File file = new File(filePath);
            if (!file.exists()) {
                throw new RuntimeException("File not found: " + filePath);
            }

            PDDocument document = Loader.loadPDF(file);
            int pageCount = document.getNumberOfPages();
            document.close();

            return pageCount;
        } catch (IOException e) {
            throw new RuntimeException("Failed to extract pages from PDF: " + e.getMessage(), e);
        }
    }

    /**
     * Get the number of pages from byte array (for uploaded files)
     * @param pdfBytes PDF file as byte array
     * @return Number of pages
     */
    public int getPageCount(byte[] pdfBytes) {
        try {
            PDDocument document = Loader.loadPDF(pdfBytes);
            int pageCount = document.getNumberOfPages();
            document.close();

            return pageCount;
        } catch (IOException e) {
            throw new RuntimeException("Failed to extract pages from PDF: " + e.getMessage(), e);
        }
    }
}
