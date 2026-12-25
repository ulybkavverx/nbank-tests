package iteration2.api;

import api.assertions.AccountAssertions;
import api.generators.RandomData;
import api.models.Account;
import api.models.CreateUserRequest;
import api.models.TransferMoneyRequest;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.steps.AdminSteps;
import api.requests.steps.UserSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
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
Изолируем тесты переводов от внешнего сервиса Fraud Check
WireMock возвращает успешный ответ SUCCESS / APPROVED
 */
@ExtendWith(FraudCheckWireMockExtension.class)
@FraudCheckMock
public class TransferMoneyTest extends BaseTest {

    // шаги для отправителя и получателя перевода
    private UserSteps senderSteps;
    private UserSteps receiverSteps;

    // общие проверки балансов через api и бд
    private AccountAssertions accountAssertions;

    // создание новых пользователей и авторизация перед каждым тестом
    @BeforeEach
    public void setUp() {
        accountAssertions = new AccountAssertions(softly);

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

    // выполнение перевода от имени отправителя
    private void transfer(int senderAccountId, int receiverAccountId, double amount, int expectedStatusCode) {
        senderSteps.transferMoney(
                senderAccountId,
                receiverAccountId,
                amount,
                expectedStatusCode
        );
    }

    // выполнение успешного перевода и проверка балансов через api и бд
    private void performSuccessfulTransfer(
            UserSteps senderUser, int senderAccountIdx, UserSteps receiverUser, int receiverAccountIdx, double amount) {
        Account senderBefore = senderUser.getAccount(senderAccountIdx);
        Account receiverBefore = receiverUser.getAccount(receiverAccountIdx);

        transfer(
                senderBefore.getId(),
                receiverBefore.getId(),
                amount,
                HttpStatus.SC_OK
        );

        accountAssertions.assertSuccessfulTransferBalances(
                senderUser,
                senderBefore,
                receiverUser,
                receiverBefore,
                amount
        );
    }

    // выполнение отклоненного перевода и проверка неизменности балансов
    private void performRejectedTransfer(
            UserSteps senderUser,
            Account senderBefore,
            UserSteps receiverUser,
            Account receiverBefore,
            double amount,
            int expectedStatusCode
    ) {
        transfer(
                senderBefore.getId(),
                receiverBefore.getId(),
                amount,
                expectedStatusCode
        );

        accountAssertions.assertBalancesUnchanged(
                senderUser,
                senderBefore,
                receiverUser,
                receiverBefore
        );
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
        Account senderBefore = senderSteps.getAccount(0);
        Account receiverBefore = receiverSteps.getAccount(1);

        performRejectedTransfer(
                senderSteps,
                senderBefore,
                receiverSteps,
                receiverBefore,
                amount,
                HttpStatus.SC_BAD_REQUEST
        );
    }

    // ТС 21: Перевод суммы, равной балансу отправителя
    @Test
    public void transferAmountEqualSendersBalance() {
        double amount = senderSteps.getAccount(0).getBalance();
        performSuccessfulTransfer(senderSteps, 0, receiverSteps, 1, amount);
    }

    // ТС 22: Перевод суммы больше баланса отправителя
    @Test
    public void negativeTransferMoreThanBalanceTest() {
        Account senderBefore = senderSteps.getAccount(0);
        Account receiverBefore = receiverSteps.getAccount(1);

        double amount = senderBefore.getBalance() + 1;

        performRejectedTransfer(
                senderSteps,
                senderBefore,
                receiverSteps,
                receiverBefore,
                amount,
                HttpStatus.SC_BAD_REQUEST
        );
    }

    // ТС 23: Перевод между своими аккаунтами
    // Используем стандартный успешный ответ Fraud Check,
    // чтобы перевод между своими счетами выполнялся без блокировки или дополнительной проверки
    @Test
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

    // ТС: 25 попытка перевода денег юзером с чужого счета
    @Test
    public void userCannotTransferMoneyFromAnotherUsersAccountTest() {
        double amount = RandomData.randomNonBoundaryTransferAmount();

        // получение чужого счета, с которого пытаемся списать деньги и пополняем чужой счет
        Account foreignAccount = receiverSteps.getAccount(0);
        receiverSteps.fundAtLeast(foreignAccount.getId(), amount);

        // получение актуального состояния чужого счета после пополнения
        Account foreignAccountBefore = receiverSteps.getAccountById(foreignAccount.getId());
        // получение состояния своего счета до попытки перевода
        Account ownAccountBefore = senderSteps.getAccount(0);

        performRejectedTransfer(
                receiverSteps,
                foreignAccountBefore,
                senderSteps,
                ownAccountBefore,
                amount,
                HttpStatus.SC_FORBIDDEN
        );
    }

    // перевод денег без авторизации
    @Test
    public void userCannotTransferMoneyWithoutAuthorizationTest() {
        // получение состояния счетов до перевода
        Account senderBefore = senderSteps.getAccount(0);
        Account receiverBefore = receiverSteps.getAccount(1);

        // генерация валидной суммы перевода
        double amount = RandomData.randomNonBoundaryTransferAmount();

        // формирование валидного запроса на перевод
        TransferMoneyRequest request = TransferMoneyRequest.builder()
                .senderAccountId(senderBefore.getId())
                .receiverAccountId(receiverBefore.getId())
                .amount(amount)
                .build();

        // отправка запроса без авторизации и ожидаем 401
        new CrudRequester(
                RequestSpecs.unauthSpec(),
                Endpoint.TRANSFER_MONEY,
                ResponseSpecs.requestReturnsStatusCode(HttpStatus.SC_UNAUTHORIZED)
        ).post(request);

        // проверка неизменности обоих балансов через api и бд
        accountAssertions.assertBalancesUnchanged(
                senderSteps,
                senderBefore,
                receiverSteps,
                receiverBefore
        );
    }
}
