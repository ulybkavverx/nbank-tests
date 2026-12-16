package iteration2.api;

import api.database.DataBaseAssertions;
import api.generators.RandomData;
import api.models.Account;
import api.models.CreateUserRequest;
import api.requests.steps.AdminSteps;
import api.requests.steps.UserSteps;
import common.annotations.APIVersion;
import common.annotations.FraudCheckMock;
import iteration1.api.BaseTest;
import iteration1.api.FraudCheckWireMockExtension;
import org.apache.http.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@APIVersion("with_database")
/*
Подключение FraudCheckWireMockExtension и добавление @FraudCheckMock, тк есть проблема в CI:
Backend при переводе обращается к сервису Fraud Check по адресу host.docker.internal:8090
В TransferMoneyTest WireMock раньше не запускался
Поэтому проверка перевода могла зависеть от реального ответа Fraud Check,
а перевод мог получить статус VERIFICATION_REQUIRED вместо обычного успешного выполнения
Из-за этого балансы не менялись, хотя тест ожидал успешный перевод

Итог:
@ExtendWith(FraudCheckWireMockExtension.class) подключает расширение, которое запускает WireMock
@FraudCheckMock задаёт тестовый ответ Fraud Check. По умолчанию это SUCCESS и APPROVED
Изоляция тест от внешнего сервиса Fraud Check, чтобы он проверял именно перевод между своими счетами,
a не зависел от результата проверки мошенничества
 */
@ExtendWith(FraudCheckWireMockExtension.class)
public class TransferMoneyTest extends BaseTest {

    // шаги для отправителя и получателя перевода
    private UserSteps senderSteps;
    private UserSteps receiverSteps;

    // создание новых пользователей и авторизация перед каждым тестом
    @BeforeEach
    public void setUp() {
        CreateUserRequest sender = AdminSteps.createUser();
        senderSteps = new UserSteps(sender.getUsername(), sender.getPassword());

        CreateUserRequest receiver = AdminSteps.createUser();
        receiverSteps = new UserSteps(receiver.getUsername(), receiver.getPassword());

        // создание счетов(2 шт)
        senderSteps.createAccount();
        senderSteps.createAccount();
        receiverSteps.createAccount();
        receiverSteps.createAccount();

        for (Account account : senderSteps.getAccounts()) {
            senderSteps.fundAtLeast(account.getId(), RandomData.MAX_TRANSFER);
        }
    }

    // получение акка пользователя по его индексу в списке
    private Account getAccount(UserSteps userSteps, int accountIdx) {
        return userSteps.getAccounts().get(accountIdx);
    }

    // получение акка пользователя по его id, чтобы после перевода проверить именно тот же счет
    private Account getAccountById(UserSteps userSteps, int accountId) {
        return userSteps.getAccounts().stream()
                .filter(account -> account.getId() == accountId)
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "Аккаунт с ID: " + accountId + " не найден"
                ));
    }

    // выполнение перевода от имени отправителя
    private void transfer(int senderAccountId, int receiverAccountId, double amount, int expectedStatusCode) {
        senderSteps.transferMoney(
                senderAccountId,
                receiverAccountId,
                amount,
                expectedStatusCode
        );
    }

    // проверка, что баланс изменился на ожид сумму
    private void assertBalanceEquals(double actualBalance, double expectedBalance, String description) {
        softly.assertThat(Math.abs(actualBalance - expectedBalance))
                .as(description)
                .isLessThanOrEqualTo(0.01);
    }

    // проверка, что после успешного перевода деньги списались со счета отправителя, добавились на счет получателя
    private void assertSuccessfulTransferBalances(
            UserSteps senderUser,
            Account senderBefore,
            UserSteps receiverUser,
            Account receiverBefore,
            double amount
    ) {
        double senderBalanceAfter = getAccountById(senderUser, senderBefore.getId()).getBalance();
        double receiverBalanceAfter = getAccountById(receiverUser, receiverBefore.getId()).getBalance();

        assertBalanceEquals(
                senderBalanceAfter,
                senderBefore.getBalance() - amount,
                "Баланс отправителя после перевода"
        );

        assertBalanceEquals(
                receiverBalanceAfter,
                receiverBefore.getBalance() + amount,
                "Баланс получателя после перевода"
        );

        // проверка баланса отправителя через бд
        DataBaseAssertions.assertAccountBalance((long) senderBefore.getId(), senderBefore.getBalance() - amount);
        // проверка баланса получателя через бд
        DataBaseAssertions.assertAccountBalance((long) receiverBefore.getId(), receiverBefore.getBalance() + amount);
    }

    // выполнение успешного перевода и проверка балансов через api и бд
    private void performSuccessfulTransfer(
            UserSteps senderUser, int senderAccountIdx, UserSteps receiverUser, int receiverAccountIdx, double amount) {
        Account senderBefore = getAccount(senderUser, senderAccountIdx);
        Account receiverBefore = getAccount(receiverUser, receiverAccountIdx);

        transfer(
                senderBefore.getId(),
                receiverBefore.getId(),
                amount,
                HttpStatus.SC_OK
        );

        assertSuccessfulTransferBalances(senderUser, senderBefore, receiverUser, receiverBefore, amount);
    }

    // проверка, что отклоненный перевод не изменил балансы счетов
    private void assertBalancesUnchanged(
            UserSteps senderUser,
            Account senderBefore,
            UserSteps receiverUser,
            Account receiverBefore
    ) {
        double senderBalanceAfter = getAccountById(senderUser, senderBefore.getId()).getBalance();
        double receiverBalanceAfter = getAccountById(receiverUser, receiverBefore.getId()).getBalance();

        assertBalanceEquals(
                senderBalanceAfter,
                senderBefore.getBalance(),
                "Баланс отправителя после отклонённого перевода"
        );

        assertBalanceEquals(
                receiverBalanceAfter,
                receiverBefore.getBalance(),
                "Баланс получателя после отклонённого перевода"
        );

        // проверка, что баланс отправителя НЕ изменился в бд
        DataBaseAssertions.assertAccountBalance((long) senderBefore.getId(), senderBefore.getBalance());
        // проверка, что баланс получателя НЕ изменился в бд
        DataBaseAssertions.assertAccountBalance((long) receiverBefore.getId(), receiverBefore.getBalance());
    }

    // ТС 12: успешное пополнение обычной суммы
    @Test
    public void successfulTransferRegularAmountTest() {
        double amount = RandomData.randomNonBoundaryTransferAmount();
        performSuccessfulTransfer(senderSteps, 0, receiverSteps, 1, amount);
    }

    // ТС 13-16: Успешный перевод граничных сумм
    @ParameterizedTest
    @ValueSource(doubles = {1, 0.01, 9999.99, 10_000})
    public void successfulTransferBoundaryAmountTest(double amount) {
        performSuccessfulTransfer(senderSteps, 0, receiverSteps, 1, amount);
    }

    // ТС 17-20: Негативные тесты, невалидные граничные суммы
    @ParameterizedTest
    @ValueSource(doubles = {10001, 10000.01, 0, -1})
    public void invalidTransferTest(double amount) {
        Account senderBefore = getAccount(senderSteps, 0);
        Account receiverBefore = getAccount(receiverSteps, 1);

        transfer(senderBefore.getId(), receiverBefore.getId(), amount, HttpStatus.SC_BAD_REQUEST);

        assertBalancesUnchanged(
                senderSteps, senderBefore,
                receiverSteps, receiverBefore
        );
    }

    // ТС 21: Перевод суммы, равной балансу отправителя
    @Test
    public void transferAmountEqualSendersBalance() {
        double amount = getAccount(senderSteps, 0).getBalance();
        performSuccessfulTransfer(senderSteps, 0, receiverSteps, 1, amount);
    }

    // ТС 22: Перевод суммы больше баланса отправителя
    @Test
    public void negativeTransferMoreThanBalanceTest() {
        Account senderBefore = getAccount(senderSteps, 0);
        Account receiverBefore = getAccount(receiverSteps, 1);

        double amount = senderBefore.getBalance() + 1;

        transfer(senderBefore.getId(), receiverBefore.getId(), amount, HttpStatus.SC_BAD_REQUEST);

        assertBalancesUnchanged(
                senderSteps, senderBefore,
                receiverSteps, receiverBefore
        );
    }

    // ТС 23: Перевод между своими аккаунтами
    // Используем стандартный успешный ответ Fraud Check,
    // чтобы перевод между своими счетами выполнялся без блокировки или дополнительной проверки
    @Test
    @FraudCheckMock
    public void transferBetweenOwnAccountsTest() {
        double amount = RandomData.randomNonBoundaryTransferAmount();
        performSuccessfulTransfer(senderSteps, 1, senderSteps, 0, amount);
    }

    // ТС 24: Перевод на чужой аккаунт
    @Test
    public void transferToAnotherUserTest() {
        double amount = RandomData.randomNonBoundaryTransferAmount();
        performSuccessfulTransfer(senderSteps, 1, receiverSteps, 0, amount);
    }
}
