package com.example.erc20.controller;

import com.example.erc20.dto.DeployResponse;
import com.example.erc20.service.DeployService;
import com.example.erc20.dto.TransferRequest;
import com.example.erc20.dto.TransferResponse;
import com.example.erc20.service.Erc20Service;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/erc20")
@Tag(name = "ERC20")
public class Erc20Controller {

    private final Erc20Service service;
    private final DeployService deployService;

    public Erc20Controller(Erc20Service service, DeployService deployService) {
        this.service = service;
        this.deployService = deployService;
    }

    @Operation(summary = "Deploy the MockToken (MTK) ERC20 contract from the configured wallet",
            description = "Mints 10,000 MTK to the deployer. Waits for the transaction to be mined and returns the "
                    + "new contract address; set it as ERC20_CONTRACT_ADDRESS to use the transfer API with it.")
    @PostMapping("/deploy")
    public DeployResponse deploy() throws Exception {
        return deployService.deploy();
    }

    @Operation(summary = "Transfer ERC20 tokens from the configured wallet to the given address")
    @PostMapping("/transfer")
    public TransferResponse transfer(@Valid @RequestBody TransferRequest request) throws Exception {
        return service.transfer(request.toAddress(), request.amount());
    }

    @ExceptionHandler({IllegalStateException.class, ArithmeticException.class})
    public ResponseEntity<Map<String, String>> handle(Exception e) {
        String msg = e instanceof ArithmeticException
                ? "Amount has more decimal places than the token supports" : e.getMessage();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", msg));
    }
}
