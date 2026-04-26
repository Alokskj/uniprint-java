package com.uniprint.service;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import com.uniprint.dto.PrintJobRequest;
import com.uniprint.dto.PrintJobResponse;
import com.uniprint.entity.PrintJob;
import com.uniprint.entity.User;
import com.uniprint.exception.ApiException;
import com.uniprint.repository.PrintJobRepository;
import com.uniprint.util.AmountCalculator;
import com.uniprint.util.PdfPageCountExtractor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.printing.PDFPrintable;
import org.apache.pdfbox.printing.Scaling;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.print.Doc;
import javax.print.DocFlavor;
import javax.print.DocPrintJob;
import javax.print.PrintException;
import javax.print.PrintServiceLookup;
import javax.print.SimpleDoc;
import javax.print.attribute.HashPrintRequestAttributeSet;
import javax.print.attribute.PrintRequestAttributeSet;
import javax.print.attribute.standard.Copies;
import javax.print.attribute.standard.MediaSizeName;
import javax.print.attribute.standard.OrientationRequested;
import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Print service handling print job operations
 * Maps to TypeScript print.controller.ts
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PrintService {

    private final PrintJobRepository printJobRepository;
    private final PdfPageCountExtractor pdfPageCountExtractor;

    @Value("${razorpay.key.id}")
    private String razorpayKeyId;

    @Value("${razorpay.key.secret}")
    private String razorpayKeySecret;

    @Value("${razorpay.webhook.secret}")
    private String razorpayWebhookSecret;

    /**
     * Get PDF page count
     * @param filePath Path to the PDF file
     * @return Number of pages
     */
    public int getPdfPageCount(String filePath) {
        return pdfPageCountExtractor.getPageCount(filePath);
    }

    /**
     * Create a print job
     * @param request Print job request
     * @param userId User ID
     * @return Print job response
     */
    public PrintJobResponse createPrintJob(PrintJobRequest request, String userId) {
        // Validate file existence
        File file = new File(request.getFilePath());
        if (!file.exists()) {
            throw ApiException.notFound("Invalid file path or file does not exist!");
        }

        // Get PDF page count
        int pageCount;
        try {
            pageCount = pdfPageCountExtractor.getPageCount(request.getFilePath());
        } catch (Exception e) {
            throw ApiException.internal("Failed to read PDF file: " + e.getMessage());
        }

        // Calculate amount
        double amount = AmountCalculator.calculate(pageCount, request.getColorMode());

        // Get available printers
        String printerName = request.getPrinterName();
        if (printerName == null || printerName.isBlank()) {
            printerName = getDefaultPrinter();
        }

        if (printerName == null || printerName.isBlank()) {
            throw ApiException.internal("No printer found");
        }

        // Create print job entity
        PrintJob printJob = PrintJob.builder()
                .userId(userId)
                .filePath(request.getFilePath())
                .fileName(file.getName())
                .printerName(printerName)
                .copies(request.getCopies() != null ? request.getCopies() : 1)
                .paperSize(request.getPaperSize() != null ? request.getPaperSize() : "A4")
                .colorMode(parseColorMode(request.getColorMode()))
                .orientation(parseOrientation(request.getOrientation()))
                .scale(parseScale(request.getScale()))
                .pages(request.getPages())
                .amount(amount)
                .status(PrintJob.PrintStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        printJob = printJobRepository.save(printJob);

        // Send to printer
        try {
            printPdf(printJob);
            printJob.setStatus(PrintJob.PrintStatus.COMPLETED);
            printJob.setUpdatedAt(LocalDateTime.now());
            printJob = printJobRepository.save(printJob);
        } catch (Exception e) {
            log.error("Failed to print document", e);
            printJob.setStatus(PrintJob.PrintStatus.FAILED);
            printJob.setUpdatedAt(LocalDateTime.now());
            printJobRepository.save(printJob);
            throw ApiException.internal("Failed to print document: " + e.getMessage());
        }

        return mapToResponse(printJob);
    }

    /**
     * Get print job by ID
     * @param printId Print job ID
     * @return Print job
     */
    public PrintJob getPrintJobById(String printId) {
        return printJobRepository.findById(printId)
                .orElseThrow(() -> ApiException.notFound("Print job not found"));
    }

    /**
     * Get print jobs by user ID
     * @param userId User ID
     * @return List of print jobs
     */
    public List<PrintJobResponse> getPrintJobsByUserId(String userId) {
        return printJobRepository.findByUserId(userId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Create Razorpay order for payment
     * @param printId Print job ID
     * @return Order details
     */
    public Order createRazorpayOrder(String printId) throws RazorpayException {
        PrintJob printJob = printJobRepository.findById(printId)
                .orElseThrow(() -> ApiException.notFound("Print job not found"));

        RazorpayClient razorpayClient = new RazorpayClient(razorpayKeyId, razorpayKeySecret);

        JSONObject orderRequest = new JSONObject();
        orderRequest.put("amount", Math.round(printJob.getAmount() * 100)); // Convert to paise
        orderRequest.put("currency", "INR");
        orderRequest.put("receipt", "receipt_" + System.currentTimeMillis());

        JSONObject notes = new JSONObject();
        notes.put("printId", printJob.getId());
        notes.put("name", "Alok");
        orderRequest.put("notes", notes);

        return razorpayClient.orders.create(orderRequest);
    }

    /**
     * Verify payment webhook signature
     * @param payload Webhook payload
     * @param signature Webhook signature
     * @return true if signature is valid
     */
    public boolean verifyWebhookSignature(String payload, String signature) {
        try {
            return Utils.verifyWebhookSignature(payload, signature, razorpayWebhookSecret);
        } catch (Exception e) {
            log.error("Failed to verify webhook signature", e);
            return false;
        }
    }

    /**
     * Complete print job after payment verification
     * @param printId Print job ID
     * @return Updated print job
     */
    public PrintJob completePrintJob(String printId) {
        PrintJob printJob = printJobRepository.findById(printId)
                .orElseThrow(() -> ApiException.notFound("Print job not found"));

        try {
            printPdf(printJob);
            printJob.setStatus(PrintJob.PrintStatus.COMPLETED);
            printJob.setUpdatedAt(LocalDateTime.now());
            printJob = printJobRepository.save(printJob);
        } catch (Exception e) {
            log.error("Failed to print document after payment", e);
            printJob.setStatus(PrintJob.PrintStatus.FAILED);
            printJob.setUpdatedAt(LocalDateTime.now());
            printJobRepository.save(printJob);
            throw ApiException.internal("Failed to print document: " + e.getMessage());
        }

        return printJob;
    }

    /**
     * Get default printer name
     * @return Printer name or null if none found
     */
    private String getDefaultPrinter() {
        javax.print.PrintService[] services = PrintServiceLookup.lookupPrintServices(null, null);
        if (services != null && services.length > 0) {
            return services[0].getName();
        }
        return null;
    }

    /**
     * Print PDF document
     * @param printJob Print job entity
     */
    private void printPdf(PrintJob printJob) throws PrintException, IOException {
        File pdfFile = new File(printJob.getFilePath());
        try (PDDocument document = Loader.loadPDF(pdfFile)) {
            // Get print service
            javax.print.PrintService selectedService = null;
            javax.print.PrintService[] services = PrintServiceLookup.lookupPrintServices(null, null);

            for (javax.print.PrintService service : services) {
                if (service.getName().equals(printJob.getPrinterName())) {
                    selectedService = service;
                    break;
                }
            }

            if (selectedService == null && services.length > 0) {
                selectedService = services[0];
            }

            if (selectedService == null) {
                throw new PrintException("No suitable printer found");
            }

            // Set up print job
            PDFPrintable printable = new PDFPrintable(document,
                    printJob.getScale() == PrintJob.Scale.ACTUAL_SIZE ?
                            Scaling.ACTUAL_SIZE : Scaling.SCALE_TO_FIT);

            PrintRequestAttributeSet attributes = new HashPrintRequestAttributeSet();
            attributes.add(new Copies(printJob.getCopies()));
            attributes.add(MediaSizeName.ISO_A4);
            attributes.add(printJob.getOrientation() == PrintJob.Orientation.LANDSCAPE ?
                    OrientationRequested.LANDSCAPE : OrientationRequested.PORTRAIT);

            DocPrintJob job = selectedService.createPrintJob();
            Doc doc = new SimpleDoc(printable, DocFlavor.SERVICE_FORMATTED.PRINTABLE, null);
            job.print(doc, attributes);
        }
    }

    private PrintJob.ColorMode parseColorMode(String colorMode) {
        if (colorMode == null) return PrintJob.ColorMode.GRAYSCALE;
        return "color".equalsIgnoreCase(colorMode) ?
                PrintJob.ColorMode.COLOR : PrintJob.ColorMode.GRAYSCALE;
    }

    private PrintJob.Orientation parseOrientation(String orientation) {
        if (orientation == null) return PrintJob.Orientation.PORTRAIT;
        return "landscape".equalsIgnoreCase(orientation) ?
                PrintJob.Orientation.LANDSCAPE : PrintJob.Orientation.PORTRAIT;
    }

    private PrintJob.Scale parseScale(String scale) {
        if (scale == null) return PrintJob.Scale.FIT;
        return "actualSize".equalsIgnoreCase(scale) ?
                PrintJob.Scale.ACTUAL_SIZE : PrintJob.Scale.FIT;
    }

    private PrintJobResponse mapToResponse(PrintJob printJob) {
        return PrintJobResponse.builder()
                .id(printJob.getId())
                .userId(printJob.getUserId())
                .filePath(printJob.getFilePath())
                .fileName(printJob.getFileName())
                .printerName(printJob.getPrinterName())
                .copies(printJob.getCopies())
                .paperSize(printJob.getPaperSize())
                .colorMode(printJob.getColorMode().name().toLowerCase())
                .orientation(printJob.getOrientation().name().toLowerCase())
                .scale(printJob.getScale().name().toLowerCase())
                .pages(printJob.getPages())
                .amount(printJob.getAmount())
                .status(printJob.getStatus().name().toLowerCase())
                .createdAt(formatDateTime(printJob.getCreatedAt()))
                .updatedAt(formatDateTime(printJob.getUpdatedAt()))
                .build();
    }

    private String formatDateTime(LocalDateTime dateTime) {
        if (dateTime == null) return null;
        return dateTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    }
}
