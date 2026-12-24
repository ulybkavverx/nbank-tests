package iteration2.api;

import api.generators.RandomData;
import api.models.CreateAccountResponse;
import api.models.CreateUserRequest;
import api.models.DepositMoneyRequest;
import api.models.TransferMoneyRequest;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.steps.AdminSteps;
import api.requests.steps.UserSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import common.annotations.APIVersion;
import iteration1.api.BaseTest;
import org.apache.http.HttpStatus;
import org.junit.jupiter.api.Test;

@APIVersion("with_database")
public class UnauthorizedAccessTest extends BaseTest {

    // создание нового юзера и получение его шагов
    private UserSteps createUserSteps() {
        CreateUserRequest user = AdminSteps.createUser();

        return new UserSteps(user.getUsername(), user.getPassword());
    }

    // получение списка счетов без авторизации
    @Test
    public void userCannotGetAccountsWithoutAuthorizationTest() {
        new CrudRequester(
                RequestSpecs.unauthSpec(),
                Endpoint.CUSTOMER_ACCOUNTS,
                ResponseSpecs.requestReturnsStatusCode(HttpStatus.SC_UNAUTHORIZED)
        ).get();
    }

    // получение профиля без авторизации
    @Test
    public void userCannotGetProfileWithoutAuthorizationTest() {
        new CrudRequester(
                RequestSpecs.unauthSpec(),
                Endpoint.PROFILE,
                ResponseSpecs.requestReturnsStatusCode(HttpStatus.SC_UNAUTHORIZED)
        ).get();
    }

    // создание счета без авторизации
    @Test
    public void userCannotCreateAccountWithoutAuthorizationTest() {
        new CrudRequester(
                RequestSpecs.unauthSpec(),
                Endpoint.ACCOUNTS,
                ResponseSpecs.requestReturnsStatusCode(HttpStatus.SC_UNAUTHORIZED)
        ).post(null);
    }

    // пополнение счета без авторизации
    @Test
    public void userCannotDepositMoneyWithoutAuthorizationTest() {
        UserSteps userSteps = createUserSteps();
        CreateAccountResponse account = userSteps.createAccount();

        DepositMoneyRequest request = DepositMoneyRequest.builder()
                .accountId(account.getId())
                .amount(RandomData.randomNonBoundaryDepositAmount())
                .build();

        new CrudRequester(
                RequestSpecs.unauthSpec(),
                Endpoint.DEPOSIT_MONEY,
                ResponseSpecs.requestReturnsStatusCode(HttpStatus.SC_UNAUTHORIZED)
        ).post(request);
    }

    // перевод денег без авторизации
    @Test
    public void userCannotTransferMoneyWithoutAuthorizationTest() {
        UserSteps senderSteps = createUserSteps();
        UserSteps receiverSteps = createUserSteps();

        CreateAccountResponse senderAccount = senderSteps.createAccount();
        CreateAccountResponse receiverAccount = receiverSteps.createAccount();

        double amount = RandomData.randomNonBoundaryTransferAmount();

        senderSteps.fundAtLeast((int) senderAccount.getId(), amount);

        TransferMoneyRequest request = TransferMoneyRequest.builder()
                .senderAccountId((int) senderAccount.getId())
                .receiverAccountId((int) receiverAccount.getId())
                .amount(amount)
                .build();

        new CrudRequester(
                RequestSpecs.unauthSpec(),
                Endpoint.TRANSFER_MONEY,
                ResponseSpecs.requestReturnsStatusCode(HttpStatus.SC_UNAUTHORIZED)
        ).post(request);
    }
}
