# ERC-20 Transfer Service

A Spring Boot REST API that deploys an ERC-20 token and transfers it on Ethereum, using [Web3j](https://github.com/LFDT-web3j/web3j). Out of the box it targets the **Sepolia** testnet.

- **Deploy** a `MockToken` (MTK) ERC-20 contract from your wallet. It mints 10,000 MTK to you.
- **Transfer** tokens from your wallet to any address.
- **Swagger UI** for trying the API in a browser.

Transactions are signed locally with your private key. The key never leaves the app.

## Tech stack

| | |
| --- | --- |
| Language | Java 17 |
| Framework | Spring Boot 3.3.5 (Web, Validation) |
| Blockchain client | Web3j 4.12.2 |
| API docs | springdoc-openapi 2.6.0 |
| Contract | Solidity ^0.8.20, OpenZeppelin ERC-20 |
| Build | Maven |

## Project structure

```
.
├── contracts/
│   └── MockToken.sol                  # ERC-20 token source (reference only)
├── src/main/java/com/example/erc20/
│   ├── Erc20TransferApplication.java  # Spring Boot entry point
│   ├── config/
│   │   ├── Web3Config.java            # Web3j client + Credentials beans
│   │   └── Web3Properties.java        # Binds the web3.* settings
│   ├── controller/
│   │   └── Erc20Controller.java       # REST endpoints + error handling
│   ├── dto/                           # Request/response records
│   └── service/
│       ├── DeployService.java         # Deploys MockToken, waits for the receipt
│       └── Erc20Service.java          # Reads decimals(), sends transfer()
├── src/main/resources/
│   ├── application.yml
│   └── contracts/MockToken.bin        # Compiled bytecode used for deployment
├── .env.example
└── pom.xml
```

## Prerequisites

- **JDK 17** or newer
- **Maven 3.8+**
- **An Ethereum RPC URL.** A public Sepolia node works, as do Infura and Alchemy.
- **A test wallet with Sepolia ETH** for gas. Get some from a Sepolia faucet.

> ⚠️ Use a dedicated test wallet. Never use a private key that controls real funds.

## Configuration

Settings are read from environment variables, or from a `.env` file in the project root. The `.env` file is git-ignored.

```bash
cp .env.example .env
```

| Variable | Description | Example |
| --- | --- | --- |
| `RPC_URL` | JSON-RPC endpoint of an Ethereum node | `https://ethereum-sepolia-rpc.publicnode.com` |
| `CHAIN_ID` | Network chain ID, used for signing (EIP-155). Defaults to `1`. | `11155111` (Sepolia) |
| `PRIVATE_KEY` | Hex private key of the sending wallet, with or without `0x` | `<your-test-key>` |
| `ERC20_CONTRACT_ADDRESS` | Token contract used by `/transfer` | `0x...` |

## Running

```bash
mvn spring-boot:run
```

The app starts on **http://localhost:8080**.

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI spec: http://localhost:8080/v3/api-docs

To build a runnable jar:

```bash
mvn clean package
java -jar target/erc20-transfer-0.0.1-SNAPSHOT.jar
```

## API

Base path: `/api/erc20`

### `POST /deploy`

Deploys a new `MockToken` (name "Mock Token", symbol MTK, 18 decimals) and mints 10,000 MTK to the wallet. The call waits until the transaction is mined, for up to about 2 minutes.

```bash
curl -X POST http://localhost:8080/api/erc20/deploy
```

```json
{
  "transactionHash": "0x...",
  "contractAddress": "0x...",
  "deployer": "0x...",
  "name": "Mock Token",
  "symbol": "MTK",
  "initialSupplyMintedToDeployer": "10000"
}
```

To use the new token with `/transfer`, set `contractAddress` as `ERC20_CONTRACT_ADDRESS` and restart the app.

### `POST /transfer`

Transfers tokens from the wallet to `toAddress`. The amount is in whole token units, so `1.5` means 1.5 MTK, not wei. The call returns as soon as the transaction is sent and does not wait for it to be mined.

```bash
curl -X POST http://localhost:8080/api/erc20/transfer \
  -H "Content-Type: application/json" \
  -d '{"toAddress":"0x000000000000000000000000000000000000dEaD","amount":1.5}'
```

```json
{
  "transactionHash": "0x...",
  "from": "0x...",
  "to": "0x000000000000000000000000000000000000dEaD",
  "amount": "1.5"
}
```

**Validation:** `toAddress` must match `0x` followed by 40 hex characters. `amount` must be greater than 0.

Paste the transaction hash into [Sepolia Etherscan](https://sepolia.etherscan.io) to track it.

### Errors

Errors come back as **400 Bad Request** with a JSON body:

```json
{ "error": "Gas estimation failed (insufficient token balance?): ..." }
```

Common causes:

- not enough ETH for gas
- not enough token balance
- the amount has more decimal places than the token supports
- a wrong contract address or network

## How it works

1. **Encode.** The service describes the contract call with a Web3j `Function` and ABI-encodes it with `FunctionEncoder`.
2. **Estimate.** It calls `eth_estimateGas` and adds a 20% buffer, so a doomed transaction fails before anything is sent.
3. **Sign and send.** `RawTransactionManager` fetches the nonce, signs locally with the key and chain ID, and sends with `eth_sendRawTransaction`.
4. **Confirm (deploy only).** `PollingTransactionReceiptProcessor` polls every 3 seconds for the receipt, which holds the new contract address.

Reads, such as `decimals()`, use `eth_call`. They need no signature and no gas.

## Updating the contract

`contracts/MockToken.sol` is there for reference. The app deploys the compiled bytecode in `src/main/resources/contracts/MockToken.bin`. If you change the contract:

1. Compile it with Remix, Hardhat or `solc --bin`, including the OpenZeppelin imports.
2. Replace `MockToken.bin` with the new hex bytecode.
3. If the name, symbol or supply changed, update the values returned in `DeployService`.

## Limitations

- Uses legacy `gasPrice` transactions, not EIP-1559.
- Sends from a single wallet with no nonce management, so concurrent transfers can collide.
- `/transfer` doesn't wait for confirmation, and there is no endpoint for checking a transaction's status.
- No balance or read-only endpoints yet.

## Security

- Never commit `.env` or real private keys.
- In production, load keys from a secrets manager or sign with a KMS or HSM.
- The API has no authentication. Anyone who can reach it can spend the wallet's tokens and gas, so don't expose it publicly as-is.
