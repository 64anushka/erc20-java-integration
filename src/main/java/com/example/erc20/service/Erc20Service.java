package com.example.erc20.service;

import com.example.erc20.config.Web3Properties;
import com.example.erc20.dto.TransferResponse;
import org.springframework.stereotype.Service;
import org.web3j.abi.FunctionEncoder;
import org.web3j.abi.FunctionReturnDecoder;
import org.web3j.abi.TypeReference;
import org.web3j.abi.datatypes.Address;
import org.web3j.abi.datatypes.Function;
import org.web3j.abi.datatypes.Type;
import org.web3j.abi.datatypes.generated.Uint256;
import org.web3j.abi.datatypes.generated.Uint8;
import org.web3j.crypto.Credentials;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.core.DefaultBlockParameterName;
import org.web3j.protocol.core.methods.request.Transaction;
import org.web3j.protocol.core.methods.response.EthSendTransaction;
import org.web3j.tx.RawTransactionManager;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Collections;
import java.util.List;

@Service
public class Erc20Service {

    private final Web3j web3j;
    private final Credentials credentials;
    private final Web3Properties props;
    private final RawTransactionManager txManager;

    public Erc20Service(Web3j web3j, Credentials credentials, Web3Properties props) {
        this.web3j = web3j;
        this.credentials = credentials;
        this.props = props;
        this.txManager = new RawTransactionManager(web3j, credentials, props.chainId());
    }

    public TransferResponse transfer(String toAddress, BigDecimal amount) throws IOException {
        int decimals = getDecimals();
        BigInteger rawAmount = amount.movePointRight(decimals).toBigIntegerExact();

        Function function = new Function(
                "transfer",
                List.of(new Address(toAddress), new Uint256(rawAmount)),
                Collections.emptyList());
        
        String data = FunctionEncoder.encode(function);

        String from = credentials.getAddress();
        String contract = props.erc20ContractAddress();

        BigInteger gasPrice = web3j.ethGasPrice().send().getGasPrice();
        var estimate = web3j.ethEstimateGas(Transaction.createFunctionCallTransaction(
                from, null, null, null, contract, BigInteger.ZERO, data)).send();
        if (estimate.hasError()) {
            throw new IllegalStateException("Gas estimation failed (insufficient token balance?): "
                    + estimate.getError().getMessage());
        }
        // 20% buffer over the estimate
        BigInteger gasLimit = estimate.getAmountUsed().multiply(BigInteger.valueOf(12)).divide(BigInteger.TEN);

        EthSendTransaction sent = txManager.sendTransaction(gasPrice, gasLimit, contract, data, BigInteger.ZERO);
        if (sent.hasError()) {
            throw new IllegalStateException("Transaction failed: " + sent.getError().getMessage());
        }
        return new TransferResponse(sent.getTransactionHash(), from, toAddress, amount.toPlainString());
    }

    private int getDecimals() throws IOException {
        Function function = new Function("decimals", Collections.emptyList(),
                List.of(new TypeReference<Uint8>() {
                }));
        String result = web3j.ethCall(
                        Transaction.createEthCallTransaction(credentials.getAddress(),
                                props.erc20ContractAddress(), FunctionEncoder.encode(function)),
                        DefaultBlockParameterName.LATEST).send().getValue();
        List<Type> decoded = FunctionReturnDecoder.decode(result, function.getOutputParameters());
        if (decoded.isEmpty()) {
            throw new IllegalStateException("Could not read decimals(); check ERC20_CONTRACT_ADDRESS / RPC_URL / CHAIN_ID");
        }
        return ((BigInteger) decoded.get(0).getValue()).intValue();
    }
}
