package com.uniprint.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * DTO for Razorpay order response
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RazorpayOrderResponse {
    private String id;
    private String entity;
    private Number amount;
    private String amountPaid;
    private String amountDue;
    private String currency;
    private String receipt;
    private String status;
    private Integer attempts;
    private Long createdAt;
    private Map<String, String> notes;
}
