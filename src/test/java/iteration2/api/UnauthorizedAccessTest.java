package iteration2.api;

import api.assertions.AccountAssertions;
import api.database.DataBaseAssertions;
import api.generators.RandomData;
import api.generators.RandomModelGenerator;
import api.models.*;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.steps.AdminSteps;
import api.requests.steps.UserSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import common.annotations.APIVersion;
import iteration1.api.BaseTest;
import org.apache.http.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@APIVersion("with_database")
public class UnauthorizedAccessTest extends BaseTest {

    // общие проверки балансов через api и бд
    private AccountAssertions accountAssertions;

    @BeforeEach
    public void setUp() {
        accountAssertions = new AccountAssertions(softly);
    }

    // создание нового юзера и получение его шагов
    private UserSteps createUserSteps() {
        CreateUserRequest user = AdminSteps.createUser();

        return new UserSteps(user.getUsername(), user.getPassword());
    }

    // создание запроса без авторизации с ожидаемым статусом 401
    private CrudRequester unauthorizedRequester(Endpoint endpoint) {
        return new CrudRequester(
                RequestSpecs.unauthSpec(),
                endpoint,
                ResponseSpecs.requestReturnsStatusCode(HttpStatus.SC_UNAUTHORIZED)
        );
    }

    // получение списка счетов без авторизации
    @Test
    public void userCannotGetAccountsWithoutAuthorizationTest() {
        unauthorizedRequester(Endpoint.CUSTOMER_ACCOUNTS).get();
    }

    // получение профиля без авторизации
    @Test
    public void userCannotGetProfileWithoutAuthorizationTest() {
        unauthorizedRequester(Endpoint.PROFILE).get();
    }

    // создание счета без авторизации
    @Test
    public void userCannotCreateAccountWithoutAuthorizationTest() {
        unauthorizedRequester(Endpoint.ACCOUNTS).post(null);
    }

    // пополнение счета без авторизации
    @Test
    public void userCannotDepositMoneyWithoutAuthorizationTest() {
        // создание юзера и его банк счет
        UserSteps userSteps = createUserSteps();
        CreateAccountResponse account = userSteps.createAccount();

        // получение состояния счета до пополнения
        Account accountBefore = userSteps.getAccountById(account.getId());

        // формируем запрос с валидной суммой пополнения
        DepositMoneyRequest request = DepositMoneyRequest.builder()
                .accountId(account.getId())
                .amount(RandomData.randomNonBoundaryDepositAmount())
                .build();

        // отправка запроса без авторизации и ожидаем 401
        unauthorizedRequester(Endpoint.DEPOSIT_MONEY).post(request);

        // проверка неизменности баланса через api и бд
        accountAssertions.assertBalanceUnchanged(
                userSteps,
                accountBefore
        );
    }

    // перевод денег без авторизации
    @Test
    public void userCannotTransferMoneyWithoutAuthorizationTest() {
        // создание отправителя и получателя перевода
        UserSteps senderSteps = createUserSteps();
        UserSteps receiverSteps = createUserSteps();

        // создаем банковские счета обоих юзеров
        CreateAccountResponse senderAccount = senderSteps.createAccount();
        CreateAccountResponse receiverAccount = receiverSteps.createAccount();

        // генерация валидной суммы перевода
        double amount = RandomData.randomNonBoundaryTransferAmount();

        // пополнение счета отправителя, исключая недостаточный баланс
        senderSteps.fundAtLeast((int) senderAccount.getId(), amount);

        // получение актуального состояния счетов до перевода
        Account senderBefore = senderSteps.getAccountById(senderAccount.getId());

        Account receiverBefore = receiverSteps.getAccountById(receiverAccount.getId());

        // формирование валидного запроса на перевод
        TransferMoneyRequest request = TransferMoneyRequest.builder()
                .senderAccountId((int) senderAccount.getId())
                .receiverAccountId((int) receiverAccount.getId())
                .amount(amount)
                .build();

        // отправка запроса без авторизации и ожидаем 401
        unauthorizedRequester(Endpoint.TRANSFER_MONEY).post(request);

        // проверка неизменности обоих балансов через api и бд
        accountAssertions.assertBalancesUnchanged(
                senderSteps,
                senderBefore,
                receiverSteps,
                receiverBefore
        );
    }

    // создание юзера без авторизации
    @Test
    public void userCannotCreateUserWithoutAuthorizationTest() {
        // генерация валидных данных нового юзера
        CreateUserRequest request = RandomModelGenerator.generate(CreateUserRequest.class);

        // проверка отсутствия юзера в бд до запроса
        DataBaseAssertions.assertUserDoesNotExist(request.getUsername());

        // отправка запроса без авторизации и ожидаем 401
        unauthorizedRequester(Endpoint.ADMIN_USER).post(request);

        // проверка, что юзер не был создан в бд
        DataBaseAssertions.assertUserDoesNotExist(request.getUsername());
    }

    // получение списка юзеров без авторизации
    @Test
    public void userCannotGetAllUsersWithoutAuthorizationTest() {
        // запрашиваем список юзеров без авторизации и ожидаем 401
        unauthorizedRequester(Endpoint.ADMIN_USER).get();
    }
}
