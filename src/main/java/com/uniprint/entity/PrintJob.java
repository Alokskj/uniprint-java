package com.uniprint.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;

/**
 * PrintJob entity representing a print job in the system
 * Maps to MongoDB 'prints' collection
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "prints")
public class PrintJob {

    @Id
    private String id;

    @Field("userId")
    @Indexed
    private String userId;

    @Field("filePath")
    private String filePath;

    @Field("fileName")
    private String fileName;

    @Field("printerName")
    private String printerName;

    @Field("copies")
    @Builder.Default
    private Integer copies = 1;

    @Field("paperSize")
    @Builder.Default
    private String paperSize = "A4";

    @Field("colorMode")
    @Builder.Default
    private ColorMode colorMode = ColorMode.GRAYSCALE;

    @Field("orientation")
    @Builder.Default
    private Orientation orientation = Orientation.PORTRAIT;

    @Field("pages")
    private String pages;

    @Field("scale")
    @Builder.Default
    private Scale scale = Scale.FIT;

    @Field("amount")
    @Builder.Default
    private Double amount = 0.0;

    @Field("status")
    @Builder.Default
    private PrintStatus status = PrintStatus.PENDING;

    @Field("createdAt")
    private LocalDateTime createdAt;

    @Field("updatedAt")
    private LocalDateTime updatedAt;

    /**
     * Enum for color modes
     */
    public enum ColorMode {
        COLOR,
        GRAYSCALE
    }

    /**
     * Enum for page orientations
     */
    public enum Orientation {
        PORTRAIT,
        LANDSCAPE
    }

    /**
     * Enum for scale options
     */
    public enum Scale {
        FIT,
        ACTUAL_SIZE
    }

    /**
     * Enum for print job status
     */
    public enum PrintStatus {
        PENDING,
        COMPLETED,
        FAILED
    }
}
