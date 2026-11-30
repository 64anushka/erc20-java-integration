package com.example.erc20.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.web3j.crypto.Credentials;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.http.HttpService;

@Configuration
public class Web3Config {

    @Bean
    public Web3j web3j(Web3Properties props) {
        return Web3j.build(new HttpService(props.rpcUrl()));
    }

    @Bean
    public Credentials credentials(Web3Properties props) {
        String key = props.privateKey().trim();
        return Credentials.create(key.startsWith("0x") ? key.substring(2) : key);
    }
}
