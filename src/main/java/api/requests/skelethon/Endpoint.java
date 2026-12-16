package api.requests.skelethon;

import api.models.BaseModel;
import api.models.ChangeUserNameRequest;
import api.models.ChangeUserNameResponse;
import api.models.CreateAccountResponse;
import api.models.CreateUserRequest;
import api.models.CreateUserResponse;
import api.models.DepositMoneyRequest;
import api.models.DepositRequest;
import api.models.DepositResponse;
import api.models.FraudCheckResponse;
import api.models.LoginUserRequest;
import api.models.LoginUserResponse;
import api.models.TransferMoneyRequest;
import api.models.TransferRequest;
import api.models.TransferResponse;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum Endpoint {
    ADMIN_USER(
            "/admin/users",
            CreateUserRequest.class,
            CreateUserResponse.class
    ),

    LOGIN(
            "/auth/login",
            LoginUserRequest.class,
            LoginUserResponse.class
    ),

    ACCOUNTS(
            "/accounts",
            BaseModel.class,
            CreateAccountResponse.class
    ),

    CHANGE_USER_NAME(
            "/customer/profile",
            ChangeUserNameRequest.class,
            ChangeUserNameResponse.class
    ),

    DEPOSIT_MONEY(
            "/accounts/deposit",
            DepositMoneyRequest.class,
            BaseModel.class
    ),

    TRANSFER_MONEY(
            "/accounts/transfer",
            TransferMoneyRequest.class,
            BaseModel.class
    ),

    PROFILE(
            "/customer/profile",
            BaseModel.class,
            CreateUserResponse.class
    ),

    CUSTOMER_ACCOUNTS(
            "/customer/accounts",
            BaseModel.class,
            CreateUserResponse.class
    ),

    ACCOUNT_DEPOSIT(
            "/accounts/deposit",
            DepositRequest.class,
            DepositResponse.class
    ),

    ACCOUNT_TRANSFER(
            "/accounts/transfer",
            TransferRequest.class,
            TransferResponse.class
    ),

    TRANSFER_WITH_FRAUD_CHECK(
            "/accounts/transfer-with-fraud-check", // fraud-check
            TransferRequest.class,
            TransferResponse.class
    ),

    FRAUD_CHECK_STATUS(
            "/api/v1/accounts/fraud-check/{transactionId}",
            BaseModel.class,
            FraudCheckResponse.class
    );


    private final String url;
    private final Class<? extends BaseModel> requestModel;
    private final Class<? extends BaseModel> responseModel;
}
