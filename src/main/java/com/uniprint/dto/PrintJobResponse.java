package com.uniprint.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for print job response
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PrintJobResponse {
    private String id;
    private String userId;
    private String filePath;
    private String fileName;
    private String printerName;
    private Integer copies;
    private String paperSize;
    private String colorMode;
    private String orientation;
    private String pages;
    private String scale;
    private Double amount;
    private String status;
    private String createdAt;
    private String updatedAt;
}
