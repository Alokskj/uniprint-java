package com.uniprint.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for creating a print job request
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PrintJobRequest {

    @NotBlank(message = "File path is required")
    private String filePath;

    private String printerName;

    @Min(value = 1, message = "Copies must be at least 1")
    @Builder.Default
    private Integer copies = 1;

    @Builder.Default
    private String paperSize = "A4";

    @Builder.Default
    private String colorMode = "grayscale";

    @Builder.Default
    private String orientation = "portrait";

    @Builder.Default
    private String scale = "fit";

    private String pages;
}
