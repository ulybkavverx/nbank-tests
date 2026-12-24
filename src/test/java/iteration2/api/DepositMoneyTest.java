package iteration2.api;

import api.dao.AccountDao;
import api.database.Condition;
import api.database.DBRequest;
import api.database.DataBaseAssertions;
import api.generators.RandomData;
import api.models.Account;
import api.models.CreateAccountResponse;
import api.models.CreateUserRequest;
import api.requests.steps.AdminSteps;
import api.requests.steps.DataBaseSteps;
import api.requests.steps.UserSteps;
import common.annotations.APIVersion;
import iteration1.api.BaseTest;
import org.apache.http.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

@APIVersion("with_database")
public class DepositMoneyTest extends BaseTest {
    private UserSteps userSteps;

    @BeforeEach
    public void setUp() {
        CreateUserRequest user = AdminSteps.createUser();
        userSteps = new UserSteps(user.getUsername(), user.getPassword());
        userSteps.createAccount();
    }

    // получение акк текущего юзера
    private Account getCurrentAccount() {
        return userSteps.getAccounts().getFirst();
    }

    // создание нового счета и проверка начального баланса через api и бд
    private CreateAccountResponse createAccountWithZeroBalance() {
        CreateAccountResponse account = userSteps.createAccount();

        System.out.println("=== ACCOUNTS FROM API ===");
        System.out.println(userSteps.getAccounts());

        AccountDao dbAccount = DBRequest.builder()
                .requestType(DBRequest.RequestType.SELECT)
                .table("accounts")
                .where(Condition.equalTo("id", account.getId()))
                .extractAs(AccountDao.class);

        System.out.println("DB account: " + dbAccount);

        softly.assertThat(account.getBalance()).isEqualTo(0.0);
        DataBaseAssertions.assertAccountBalance(account.getId(), 0.0);
        return account;
    }

    // пополнение счета и проверка баланса через api и бд
    private void depositAndCheckBalance(long accountId, double amount) {
        // пополнение через api
        userSteps.depositMoney(accountId, amount, HttpStatus.SC_OK);

        // проверка баланса через api
        checkBalance(userSteps.getAccountBalance(accountId), amount);

        // проверка баланса через бд
        AccountDao dbAccountAfterDeposit = DBRequest.builder()
                .requestType(DBRequest.RequestType.SELECT)
                .table("accounts")
                .where(Condition.equalTo("id", accountId))
                .extractAs(AccountDao.class);

        System.out.println("DB account AFTER deposit: " + dbAccountAfterDeposit);

        DataBaseAssertions.assertAccountBalance(accountId, amount);
    }

    // получение баланса счета из бд
    private double getDbBalance(long accountId) {
        AccountDao accountDao = DataBaseSteps.getAccountById(accountId);

        assertThat(accountDao).isNotNull();

        return accountDao.getBalance();
    }

    // проверка, что баланс НЕ изменился через api и бд
    private void checkBalanceUnchanged(UserSteps steps, long accountId, double balanceBefore, double balanceBeforeDb) {
        checkBalance(steps.getAccountBalance(accountId), balanceBefore);
        DataBaseAssertions.assertAccountBalanceUnchanged(accountId, balanceBeforeDb);
    }

    // проверка баланса с допустимой погрешностью
    private void checkBalance(double actualBalance, double expectedBalance) {
        softly.assertThat(actualBalance).isCloseTo(expectedBalance, within(0.001));
    }

    // ТС 01: успешное пополнение обычной суммы
    @Test
    public void positiveDepositMoneyRandomAmountTest() {
        // создание нового счета и проверка начального баланса через api и бд
        CreateAccountResponse account = createAccountWithZeroBalance();

        // генерация случайной допустимой суммы
        double amount = RandomData.randomNonBoundaryDepositAmount();

        // пополнение счета и проверка баланса через api и дб
        depositAndCheckBalance(account.getId(), amount);
    }

    // ТС 02-05: успешное пополнение допустимыми суммами
    @ParameterizedTest
    @ValueSource(doubles = {1, 0.01, 4999.99, 5000})
    public void positiveDepositMoneyBoundaryTest(double amount) {
        // создание нового счета и проверка начального баланса через api и бд
        CreateAccountResponse account = createAccountWithZeroBalance();

        // пополнение счета и проверка баланса через api и бд
        depositAndCheckBalance(account.getId(), amount);
    }

    // TC 06–09: пополнение недопустимыми суммами
    @ParameterizedTest
    @ValueSource(doubles = {5000.01, 5001, 0, -1})
    public void depositMoneyWithInvalidAmountTest(double amount) {
        Account accountBefore = getCurrentAccount();
        double balanceBefore = accountBefore.getBalance();
        double balanceBeforeDb = getDbBalance(accountBefore.getId());

        // ожид сервер отклонит запрос, ожид статус 400
        userSteps.depositMoney(
                accountBefore.getId(),
                amount,
                HttpStatus.SC_BAD_REQUEST
        );

        // проверка, что баланс не изменился через api и бд
        checkBalanceUnchanged(userSteps, accountBefore.getId(), balanceBefore, balanceBeforeDb);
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
        long anotherAccountId = anotherAccount.getId();

        double balanceBefore = anotherAccount.getBalance();
        double balanceBeforeDb = getDbBalance(anotherAccountId);

        // генерация допустимой суммы депозита
        double amount = RandomData.randomDepositAmount();

        // попытка пополнить чужой баланс от имени первого юзера
        userSteps.depositMoney(
                anotherAccountId,
                amount,
                HttpStatus.SC_FORBIDDEN
        );

        // проверка, что баланс пользователя petya345 не изменился через api и бд
        checkBalanceUnchanged(anotherUserSteps, anotherAccountId, balanceBefore, balanceBeforeDb);
    }

    // ТС 11: попытка депозита в несуществующий аккаунт
    @Test
    public void depositToNonExistingAccountTest() {
        Account accountBefore = getCurrentAccount();
        double balanceBefore = accountBefore.getBalance();
        double balanceBeforeDb = getDbBalance(accountBefore.getId());

        // генерация несуществующ акка
        int nonExistAccountId = RandomData.getNonExistingAccountID();

        // генерация случайной допуст суммы
        double amount = RandomData.randomDepositAmount();

        // пользователь kate0000 пытается сделать депозит в несуществующий аккаунт
        userSteps.depositMoney(
                nonExistAccountId,
                amount,
                HttpStatus.SC_FORBIDDEN
        );

        // проверка, что баланс не изменился через api и бд
        checkBalanceUnchanged(userSteps, accountBefore.getId(), balanceBefore, balanceBeforeDb);
    }
}
