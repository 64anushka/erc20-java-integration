package com.example.erc20.service;

import com.example.erc20.dto.DeployResponse;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.web3j.crypto.Credentials;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.core.methods.request.Transaction;
import org.web3j.protocol.core.methods.response.EthEstimateGas;
import org.web3j.protocol.core.methods.response.EthSendTransaction;
import org.web3j.protocol.core.methods.response.TransactionReceipt;
import org.web3j.tx.RawTransactionManager;
import org.web3j.tx.response.PollingTransactionReceiptProcessor;
import org.web3j.tx.response.TransactionReceiptProcessor;
import com.example.erc20.config.Web3Properties;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;

/** Deploys contracts/MockToken.sol (compiled bytecode in resources/contracts/MockToken.bin). */
@Service
public class DeployService {

    private static final long POLL_INTERVAL_MS = 3000;
    private static final int POLL_ATTEMPTS = 40; // ~2 minutes

    private final Web3j web3j;
    private final Credentials credentials;
    private final RawTransactionManager txManager;
    private final String bytecode;

    public DeployService(Web3j web3j, Credentials credentials, Web3Properties props) throws IOException {
        this.web3j = web3j;
        this.credentials = credentials;
        this.txManager = new RawTransactionManager(web3j, credentials, props.chainId());
        String bin = new String(new ClassPathResource("contracts/MockToken.bin").getInputStream().readAllBytes(),
                StandardCharsets.UTF_8).trim();
        this.bytecode = bin.startsWith("0x") ? bin : "0x" + bin;
    }

    public DeployResponse deploy() throws Exception {
        String from = credentials.getAddress();

        BigInteger gasPrice = web3j.ethGasPrice().send().getGasPrice();
        EthEstimateGas estimate = web3j.ethEstimateGas(
                Transaction.createContractTransaction(from, null, gasPrice, bytecode)).send();
        if (estimate.hasError()) {
            throw new IllegalStateException("Gas estimation failed (insufficient ETH for gas?): "
                    + estimate.getError().getMessage());
        }
        BigInteger gasLimit = estimate.getAmountUsed().multiply(BigInteger.valueOf(12)).divide(BigInteger.TEN);

        // "to" = empty string -> contract creation
        EthSendTransaction sent = txManager.sendTransaction(gasPrice, gasLimit, "", bytecode, BigInteger.ZERO);
        if (sent.hasError()) {
            throw new IllegalStateException("Deployment failed: " + sent.getError().getMessage());
        }
        String txHash = sent.getTransactionHash();

        TransactionReceiptProcessor processor =
                new PollingTransactionReceiptProcessor(web3j, POLL_INTERVAL_MS, POLL_ATTEMPTS);
        TransactionReceipt receipt = processor.waitForTransactionReceipt(txHash);
        if (!receipt.isStatusOK()) {
            throw new IllegalStateException("Deployment transaction reverted: " + txHash);
        }
        return new DeployResponse(txHash, receipt.getContractAddress(), from,
                "Mock Token", "MTK", "10000");
    }
}
