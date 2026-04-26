package com.uniprint.controller;

import com.razorpay.Order;
import com.razorpay.RazorpayException;
import com.uniprint.dto.FileUploadResponse;
import com.uniprint.dto.PrintJobRequest;
import com.uniprint.dto.PrintJobResponse;
import com.uniprint.dto.RazorpayOrderRequest;
import com.uniprint.entity.PrintJob;
import com.uniprint.entity.User;
import com.uniprint.service.FileUploadService;
import com.uniprint.service.PrintService;
import com.uniprint.util.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

/**
 * Print controller handling print job endpoints
 * Maps to TypeScript print.route.ts and print.controller.ts
 */
@RestController
@RequestMapping("/api/print")
@RequiredArgsConstructor
public class PrintController {

    private final PrintService printService;
    private final FileUploadService fileUploadService;

    /**
     * Upload file
     * POST /api/print/upload
     */
    @PostMapping("/upload")
    public ResponseEntity<ApiResponse<FileUploadResponse>> uploadFile(
            @RequestParam("file") MultipartFile file,
            HttpServletRequest request) {

        String baseUrl = request.getHeader("Host");
        String protocol = request.getScheme();

        FileUploadResponse uploadResponse = fileUploadService.uploadFile(file, baseUrl, protocol);

        return ResponseEntity.ok()
                .body(ApiResponse.success(200, uploadResponse));
    }

    /**
     * Create print job
     * POST /api/print
     */
    @PostMapping
    public ResponseEntity<ApiResponse<PrintJobResponse>> createPrintJob(
            @Valid @RequestBody PrintJobRequest printJobRequest,
            @AuthenticationPrincipal User user) {

        if (user == null) {
            throw new RuntimeException("User not authenticated");
        }

        PrintJobResponse printJobResponse = printService.createPrintJob(printJobRequest, user.getId());

        return ResponseEntity.ok()
                .body(ApiResponse.success(200, printJobResponse, "Print job created successfully"));
    }

    /**
     * Get print jobs for current user
     * GET /api/print
     */
    @GetMapping
    public ResponseEntity<ApiResponse<java.util.List<PrintJobResponse>>> getPrintJobs(
            @AuthenticationPrincipal User user) {

        if (user == null) {
            throw new RuntimeException("User not authenticated");
        }

        var printJobs = printService.getPrintJobsByUserId(user.getId());

        return ResponseEntity.ok()
                .body(ApiResponse.success(200, printJobs));
    }

    /**
     * Get print job by ID
     * GET /api/print/{printId}
     */
    @GetMapping("/{printId}")
    public ResponseEntity<ApiResponse<PrintJobResponse>> getPrintJob(
            @PathVariable String printId,
            @AuthenticationPrincipal User user) {

        PrintJob printJob = printService.getPrintJobById(printId);

        // Verify ownership
        if (user != null && !printJob.getUserId().equals(user.getId())) {
            throw new RuntimeException("Not authorized to access this print job");
        }

        PrintJobResponse response = PrintJobResponse.builder()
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
                .build();

        return ResponseEntity.ok()
                .body(ApiResponse.success(200, response));
    }

    /**
     * Create Razorpay order
     * POST /api/print/order
     */
    @PostMapping("/order")
    public ResponseEntity<ApiResponse<Order>> createOrder(
            @RequestBody RazorpayOrderRequest request,
            @AuthenticationPrincipal User user) throws RazorpayException {

        if (user == null) {
            throw new RuntimeException("User not authenticated");
        }

        Order order = printService.createRazorpayOrder(request.getPrintId());

        return ResponseEntity.ok()
                .body(ApiResponse.success(200, order, "Order created"));
    }

    /**
     * Verify payment webhook
     * POST /api/print/verify-payment
     */
    @PostMapping("/verify-payment")
    public ResponseEntity<ApiResponse<Void>> verifyPayment(
            @RequestBody Map<String, Object> payload,
            @RequestHeader("X-Razorpay-Signature") String signature) {

        try {
            // Convert payload to JSON string for signature verification
            com.fasterxml.jackson.databind.ObjectMapper objectMapper = new com.fasterxml.jackson.databind.ObjectMapper();
            String payloadJson = objectMapper.writeValueAsString(payload);

            boolean isValid = printService.verifyWebhookSignature(payloadJson, signature);

            if (!isValid) {
                throw new RuntimeException("Invalid signature");
            }

            // Extract print ID from payload
            @SuppressWarnings("unchecked")
            Map<String, Object> paymentEntity = (Map<String, Object>) payload.get("payload");
            if (paymentEntity != null) {
                @SuppressWarnings("unchecked")
                Map<String, Object> payment = (Map<String, Object>) paymentEntity.get("payment");
                if (payment != null) {
                    @SuppressWarnings("unchecked")
                    Map<String, String> notes = (Map<String, String>) payment.get("notes");
                    if (notes != null) {
                        String printId = notes.get("printId");
                        if (printId != null) {
                            printService.completePrintJob(printId);
                        }
                    }
                }
            }

            return ResponseEntity.ok()
                    .body(ApiResponse.success(200, "Print job completed"));
        } catch (Exception e) {
            throw new RuntimeException("Failed to verify payment: " + e.getMessage());
        }
    }

    /**
     * Get page count for uploaded PDF
     * GET /api/print/page-count
     */
    @GetMapping("/page-count")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> getPageCount(
            @RequestParam String filePath) {

        int pageCount = printService.getPdfPageCount(filePath);

        return ResponseEntity.ok()
                .body(ApiResponse.success(200, Map.of("pageCount", pageCount)));
    }
}
