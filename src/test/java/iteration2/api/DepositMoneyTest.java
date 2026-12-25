package iteration2.api;

import api.assertions.AccountAssertions;
import api.generators.RandomData;
import api.models.Account;
import api.models.CreateAccountResponse;
import api.models.CreateUserRequest;
import api.models.DepositMoneyRequest;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@APIVersion("with_database")
public class DepositMoneyTest extends BaseTest {
    private UserSteps userSteps;
    private AccountAssertions accountAssertions;
    private static final double INITIAL_ACCOUNT_BALANCE = 0.0;

    @BeforeEach
    public void setUp() {
        accountAssertions = new AccountAssertions(softly);

        CreateUserRequest user = AdminSteps.createUser();
        userSteps = new UserSteps(user.getUsername(), user.getPassword());
        CreateAccountResponse account = userSteps.createAccount();

        // проверка начального баланса через api и бд
        softly.assertThat(account.getBalance()).isEqualTo(INITIAL_ACCOUNT_BALANCE);

        accountAssertions.assertAccountBalance(
                userSteps,
                account.getId(),
                INITIAL_ACCOUNT_BALANCE
        );
    }

    // пополнение счета и проверка баланса через api и бд
    private void depositAndCheckBalance(double amount) {
        Account accountBefore = userSteps.getAccount(0);

        userSteps.depositMoney(
                accountBefore.getId(),
                amount,
                HttpStatus.SC_OK
        );

        accountAssertions.assertAccountBalance(
                userSteps,
                accountBefore.getId(),
                accountBefore.getBalance() + amount
        );
    }

    // отклоненное пополнение и проверка неизменности баланса
    private void performRejectedDeposit(
            UserSteps accountOwner,
            Account accountBefore,
            long targetAccountId,
            double amount,
            int expectedStatusCode
    ) {
        userSteps.depositMoney(
                targetAccountId,
                amount,
                expectedStatusCode
        );

        accountAssertions.assertBalanceUnchanged(
                accountOwner,
                accountBefore
        );
    }

    // ТС 01: успешное пополнение обычной суммы
    @Test
    public void positiveDepositMoneyRandomAmountTest() {
        // генерация случайной допустимой суммы
        double amount = RandomData.randomNonBoundaryDepositAmount();

        // пополнение счета и проверка баланса через api и дб
        depositAndCheckBalance(amount);
    }

    // ТС 02-05: успешное пополнение допустимыми суммами
    @ParameterizedTest
    @ValueSource(doubles = {1, 0.01, 4999.99, 5000})
    public void positiveDepositMoneyBoundaryTest(double amount) {
        // пополнение счета и проверка баланса через api и бд
        depositAndCheckBalance(amount);
    }

    // TC 06–09: пополнение недопустимыми суммами
    @ParameterizedTest
    @ValueSource(doubles = {5000.01, 5001, 0, -1})
    public void depositMoneyWithInvalidAmountTest(double amount) {
        Account accountBefore = userSteps.getAccount(0);

        performRejectedDeposit(
                userSteps,
                accountBefore,
                accountBefore.getId(),
                amount,
                HttpStatus.SC_BAD_REQUEST
        );
    }

    // ТС 10: попытка депозита в чужой аккаунт
    @Test
    public void depositToAnotherUserAccountTest() {
        // создание второго случайного юзера
        CreateUserRequest anotherUser = AdminSteps.createUser();

        UserSteps anotherUserSteps = new UserSteps(
                anotherUser.getUsername(),
                anotherUser.getPassword()
        );

        // создание счёта второго юзера
        CreateAccountResponse anotherAccount = anotherUserSteps.createAccount();
        Account accountBefore = anotherUserSteps.getAccountById(anotherAccount.getId());

        // проверка начального баланса чужого счета
        accountAssertions.assertAccountBalance(
                anotherUserSteps,
                accountBefore.getId(),
                INITIAL_ACCOUNT_BALANCE
        );

        // генерация допустимой суммы депозита
        double amount = RandomData.randomDepositAmount();

        // попытка пополнить чужой баланс от имени первого юзера
        performRejectedDeposit(
                anotherUserSteps,
                accountBefore,
                accountBefore.getId(),
                amount,
                HttpStatus.SC_FORBIDDEN
        );
    }

    // ТС 11: попытка депозита в несуществующий аккаунт
    @Test
    public void depositToNonExistingAccountTest() {
        Account accountBefore = userSteps.getAccount(0);

        // генерация несуществующ акка
        int nonExistAccountId = RandomData.getNonExistingAccountID();

        // генерация случайной допуст суммы
        double amount = RandomData.randomDepositAmount();

        performRejectedDeposit(
                userSteps,
                accountBefore,
                nonExistAccountId,
                amount,
                HttpStatus.SC_FORBIDDEN
        );
    }

    // ТС 12: пополнение счета без авторизации
    @Test
    public void userCannotDepositMoneyWithoutAuthorizationTest() {
        // получение состояния счета до пополнения
        Account accountBefore = userSteps.getAccount(0);

        // формируем запрос с валидной суммой пополнения
        DepositMoneyRequest request = DepositMoneyRequest.builder()
                .accountId(accountBefore.getId())
                .amount(RandomData.randomNonBoundaryDepositAmount())
                .build();

        // отправка запроса без авторизации и ожидаем 401
        new CrudRequester(
                RequestSpecs.unauthSpec(),
                Endpoint.DEPOSIT_MONEY,
                ResponseSpecs.requestReturnsStatusCode(HttpStatus.SC_UNAUTHORIZED)
        ).post(request);

        // проверка неизменности баланса через api и бд
        accountAssertions.assertBalanceUnchanged(
                userSteps,
                accountBefore
        );
    }
}
