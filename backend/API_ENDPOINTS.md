# Bankly API – Endpoint Reference

Bankly exposes **55 HTTP endpoints** across 8 controllers. Every endpoint below is implemented in `src/main/java/com/bank/controller` and covered by the integration test suite.

- Base URL (local): `http://localhost:8080`
- Interactive docs: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Protected routes require `Authorization: Bearer <access-token>`.

## Endpoint count

| Controller | Base path | Endpoints |
| --- | --- | ---: |
| `AuthController` | `/auth` | 7 |
| `BankController` | `/bank` | 9 |
| `AddressController` | `/address` | 6 |
| `AccountController` | `/account` | 12 |
| `TransactionController` | `/transactions` | 5 |
| `BeneficiaryController` | `/beneficiaries` | 4 |
| `DashboardController` | `/dashboard` | 1 |
| `AdminController` | `/admin` | 11 |
| **Total** | | **55** |

---

## 1. Authentication (`/auth`) – 7 endpoints

| # | Method | Path | Access | Description |
| --: | --- | --- | --- | --- |
| 1 | `POST` | `/auth/register` | Public | Register a customer and return tokens |
| 2 | `POST` | `/auth/login` | Public | Sign in and return tokens |
| 3 | `POST` | `/auth/refresh` | Public | Rotate refresh token and issue a new token pair |
| 4 | `POST` | `/auth/logout` | Bearer | Revoke the given refresh token (or all sessions when omitted) |
| 5 | `GET` | `/auth/me` | Bearer | Current user profile |
| 6 | `PUT` | `/auth/me` | Bearer | Update full name and phone |
| 7 | `POST` | `/auth/change-password` | Bearer | Change password and revoke all sessions |

### Examples

```bash
# Register
curl -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Aanya Sharma","email":"aanya@example.com","password":"secret123","phone":"9876543210"}'

# Login
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@bankly.local","password":"Admin@12345"}'

# Current profile
curl http://localhost:8080/auth/me -H "Authorization: Bearer $TOKEN"
```

`register`, `login`, `refresh`, `GET /auth/me`, and `PUT /auth/me` return payloads directly:

```json
{
  "token": "<jwt>",
  "refreshToken": "<opaque-token>",
  "tokenType": "Bearer",
  "expiresIn": 1800,
  "user": {
    "id": 1,
    "fullName": "Aanya Sharma",
    "email": "aanya@example.com",
    "phone": "9876543210",
    "role": "CUSTOMER",
    "status": "ACTIVE",
    "createdAt": "2026-01-01T10:00:00Z"
  }
}
```

---

## 2. Banks and branches (`/bank`) – 9 endpoints

| # | Method | Path | Access | Description |
| --: | --- | --- | --- | --- |
| 8 | `GET` | `/bank` | Public | List active branches |
| 9 | `GET` | `/bank/pagination` | Public | Paginated active branches |
| 10 | `GET` | `/bank/{bankId}` | Public | Branch by ID |
| 11 | `GET` | `/bank/ifsc/{ifscCode}` | Public | Branch by IFSC code |
| 12 | `GET` | `/bank/contactnumber/{number}` | Public | Branch by contact number |
| 13 | `GET` | `/bank/city/{city}` | Public | Branches in a city |
| 14 | `POST` | `/bank` | Admin | Create a branch |
| 15 | `PUT` | `/bank/{bankId}` | Admin | Update branch details, address, or `active` flag |
| 16 | `DELETE` | `/bank/{bankId}` | Admin | Delete a branch with no linked accounts |

```bash
curl -X POST http://localhost:8080/bank \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "bankName": "Bankly Bank",
    "ifscCode": "BNKL0000003",
    "branchName": "Pune Camp",
    "contactNumber": "9800000003",
    "email": "hello.pune@bankly.local",
    "address": {
      "street": "12 Main Road",
      "city": "Pune",
      "state": "Maharashtra",
      "pincode": "411001"
    }
  }'
```

---

## 3. Addresses (`/address`) – 6 endpoints

| # | Method | Path | Access | Description |
| --: | --- | --- | --- | --- |
| 17 | `GET` | `/address/{addressId}` | Public | Address by ID |
| 18 | `GET` | `/address/bankid/{bankId}` | Public | Address of a branch |
| 19 | `GET` | `/address/city/{city}` | Public | Addresses in a city |
| 20 | `GET` | `/address/city/{city}/street/{street}` | Public | Addresses by city and street |
| 21 | `GET` | `/address/pincode/{pincode}` | Public | Addresses by 6-digit pincode |
| 22 | `PUT` | `/address/{addressId}` | Admin | Update an address |

---

## 4. Accounts (`/account`) – 12 endpoints

| # | Method | Path | Access | Description |
| --: | --- | --- | --- | --- |
| 23 | `POST` | `/account/{bankId}` | Bearer | Open an account at an active branch |
| 24 | `GET` | `/account` | Bearer | List own accounts |
| 25 | `GET` | `/account/pagination` | Bearer | Paginated own accounts |
| 26 | `GET` | `/account/summary` | Bearer | Balance and account-type summary |
| 27 | `GET` | `/account/lookup?accountNumber=` | Bearer | Verify a recipient account and fetch holder, bank and branch |
| 28 | `GET` | `/account/{accountId}` | Bearer | Account detail |
| 29 | `DELETE` | `/account/{accountId}` | Bearer | Close account and pay out remaining balance |
| 30 | `GET` | `/account/{accountId}/transactions` | Bearer | Paginated account history |
| 31 | `GET` | `/account/{accountId}/statement?from=&to=` | Bearer | Date-range statement (ISO dates) |
| 32 | `PATCH` | `/account/deposit/{accountNumber}/{amount}` | Bearer | Legacy path-style deposit |
| 33 | `PATCH` | `/account/withdraw/{accountNumber}/{amount}` | Bearer | Legacy path-style withdrawal |
| 34 | `PATCH` | `/account/transfer/{sender}/{receiver}/{amount}` | Bearer | Legacy path-style transfer |

```bash
# Open a SAVING account (minimum opening deposit ₹1,000)
curl -X POST http://localhost:8080/account/1 \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"accountType":"SAVING","initialDeposit":1000}'

# Verify a recipient before transferring
curl "http://localhost:8080/account/lookup?accountNumber=100987654321" \
  -H "Authorization: Bearer $TOKEN"
```

The lookup returns `accountNumber`, `accountHolderName`, `accountType`, `status`, `bankName`, `branchName`, and `ifscCode`. An unknown account returns `404 NOT_FOUND`; frozen or closed accounts are returned with their status so the UI can block the transfer.

Product rules: `SAVING` minimum ₹1,000 (3.50%), `CURRENT` minimum ₹5,000 (0.00%), `FIXED_DEPOSIT` minimum ₹10,000 (7.00%).

---

## 5. Transactions (`/transactions`) – 5 endpoints

| # | Method | Path | Access | Description |
| --: | --- | --- | --- | --- |
| 35 | `POST` | `/transactions/deposit` | Bearer | Deposit into an owned account |
| 36 | `POST` | `/transactions/withdraw` | Bearer | Withdraw from an owned account |
| 37 | `POST` | `/transactions/transfer` | Bearer | Transfer to another Bankly account |
| 38 | `GET` | `/transactions` | Bearer | Paginated history across own accounts |
| 39 | `GET` | `/transactions/{reference}` | Bearer | Transaction detail with ledger entries |

```bash
# Deposit / withdraw body
curl -X POST http://localhost:8080/transactions/deposit \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"accountNumber":100123456789,"amount":2500.00,"idempotencyKey":"dep-001","description":"Cash deposit"}'

# Transfer body
curl -X POST http://localhost:8080/transactions/transfer \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "senderAccountNumber": 100123456789,
    "receiverAccountNumber": 100987654321,
    "amount": 1000.00,
    "idempotencyKey": "trf-001",
    "description": "Rent"
  }'
```

Reusing an idempotency key for the same operation returns the original entry; reusing it for a different operation or account returns `409 IDEMPOTENCY_CONFLICT`.

Transfers validate that both accounts exist and are active. An unknown receiver returns `404 NOT_FOUND` (`Receiver account number ... does not exist`), and a frozen/closed receiver returns `422 ACCOUNT_NOT_ACTIVE`.

Every transaction entry response includes the account holder and branch context plus both parties:

```json
{
  "entryId": 12,
  "reference": "TXN-...",
  "type": "TRANSFER",
  "direction": "DEBIT",
  "accountNumber": 100123456789,
  "accountHolderName": "Aanya Sharma",
  "bankName": "Bankly Bank",
  "branchName": "Mumbai Central",
  "counterpartyName": "Rohan Mehta",
  "counterpartyBankName": "Bankly Bank",
  "counterpartyBranchName": "Bengaluru Tech Park",
  "sender": {
    "accountNumber": 100123456789,
    "name": "Aanya Sharma",
    "bankName": "Bankly Bank",
    "branchName": "Mumbai Central",
    "ifscCode": "BNKL0000001"
  },
  "receiver": {
    "accountNumber": 100987654321,
    "name": "Rohan Mehta",
    "bankName": "Bankly Bank",
    "branchName": "Bengaluru Tech Park",
    "ifscCode": "BNKL0000002"
  }
}
```

Cash deposits, withdrawals and account openings use named cash-counter parties (`Cash Deposit`, `Cash Withdrawal`, `Initial Deposit`) with the branch bank/branch details. Transaction detail responses expose the same `sender` and `receiver` at the top level alongside all ledger entries.

---

## 6. Beneficiaries (`/beneficiaries`) – 4 endpoints

| # | Method | Path | Access | Description |
| --: | --- | --- | --- | --- |
| 40 | `GET` | `/beneficiaries` | Bearer | List saved beneficiaries |
| 41 | `POST` | `/beneficiaries` | Bearer | Add a beneficiary (must reference an existing active account) |
| 42 | `PUT` | `/beneficiaries/{id}` | Bearer | Update name, bank name, or nickname |
| 43 | `DELETE` | `/beneficiaries/{id}` | Bearer | Remove a beneficiary |

```bash
curl -X POST http://localhost:8080/beneficiaries \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name":"Rohan Mehta","accountNumber":100987654321,"bankName":"Bankly Bank","nickname":"Rent"}'
```

---

## 7. Dashboard (`/dashboard`) – 1 endpoint

| # | Method | Path | Access | Description |
| --: | --- | --- | --- | --- |
| 44 | `GET` | `/dashboard` | Bearer | Total balance, monthly credits/debits, recent transactions |

---

## 8. Administration (`/admin`) – 11 endpoints

All `/admin/**` routes require the `ADMIN` role.

| # | Method | Path | Description |
| --: | --- | --- | --- |
| 45 | `GET` | `/admin/customers?query=` | Search customers (paginated) |
| 46 | `GET` | `/admin/customers/{userId}` | Customer detail with account count |
| 47 | `PATCH` | `/admin/customers/{userId}/status` | Set customer status (`ACTIVE`, `SUSPENDED`, `CLOSED`) |
| 48 | `PATCH` | `/admin/customers/{userId}/role` | Set role (`CUSTOMER` or `ADMIN`) |
| 49 | `GET` | `/admin/accounts?status=&accountType=` | List all accounts (paginated) |
| 50 | `PATCH` | `/admin/accounts/{accountId}/status` | Set account status (`ACTIVE`, `FROZEN`, `CLOSED`) |
| 51 | `POST` | `/admin/accounts/deposit` | Teller deposit for a customer account |
| 52 | `POST` | `/admin/accounts/withdraw` | Teller withdrawal for a customer account |
| 53 | `POST` | `/admin/transfers` | Teller transfer between accounts |
| 54 | `GET` | `/admin/transactions` | Audit trail of all transactions |
| 55 | `GET` | `/admin/dashboard` | Bank-wide metrics |

```bash
# Admin: freeze an account
curl -X PATCH http://localhost:8080/admin/accounts/1/status \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"status":"FROZEN"}'

# Admin: teller deposit
curl -X POST http://localhost:8080/admin/accounts/deposit \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"accountNumber":100123456789,"amount":500,"description":"Cash deposit at branch"}'
```

---

## Response envelope

Except for the auth endpoints listed above, success responses are wrapped as:

```json
{
  "statusCode": 200,
  "success": true,
  "message": "Accounts fetched",
  "data": {},
  "timestamp": "2026-01-01T10:00:00Z"
}
```

Paginated payloads use Spring-style page metadata:

```json
{
  "content": [],
  "page": 0,
  "size": 20,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true
}
```

Errors use:

```json
{
  "timestamp": "2026-01-01T10:00:00Z",
  "status": 422,
  "code": "INSUFFICIENT_FUNDS",
  "message": "Insufficient balance in account ending 6789",
  "path": "/transactions/withdraw",
  "fieldErrors": null
}
```

| Status | Meaning |
| --- | --- |
| `400` | Validation failure or malformed request |
| `401` | Missing, invalid, expired, or revoked token |
| `403` | Authenticated but not allowed |
| `404` | Resource not found or not owned by the caller |
| `409` | Duplicate, idempotency conflict, or concurrent update |
| `422` | Banking rule violation (funds, limits, account state) |
| `500` | Unexpected server error |
