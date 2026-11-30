package com.example.erc20.dto;

public record DeployResponse(
        String transactionHash,
        String contractAddress,
        String deployer,
        String name,
        String symbol,
        String initialSupplyMintedToDeployer) {
}
