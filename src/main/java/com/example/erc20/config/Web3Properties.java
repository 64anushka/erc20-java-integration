package com.example.erc20.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "web3")
public record Web3Properties(
        String rpcUrl,
        long chainId,
        String privateKey,
        String erc20ContractAddress) {
}
