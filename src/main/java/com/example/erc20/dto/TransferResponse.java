package com.example.erc20.dto;

public record TransferResponse(String transactionHash, String from, String to, String amount) {
}
