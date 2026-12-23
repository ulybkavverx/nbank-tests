package iteration2.ui;

import api.database.DataBaseAssertions;
import api.generators.RandomData;
import api.models.CreateAccountResponse;
import api.requests.steps.UserSteps;
import common.annotations.APIVersion;
import common.annotations.UserSession;
import common.storage.SessionStorage;
import iteration1.ui.BaseUiTest;
import org.junit.jupiter.api.Test;
import ui.pages.BankAlert;
import ui.pages.TransferPage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

@APIVersion("with_database")
public class TransferMoneyTest extends BaseUiTest {
    private static final double INVALID_TRANSFER_AMOUNT = RandomData.MAX_TRANSFER + 0.01;
    private static final double TRANSFER_BALANCE_RESERVE = 1.00;

    // проверка баланса через api и бд
    private void assertBalance(UserSteps steps, long accountId, double expectedBalance) {
        assertEquals(expectedBalance, steps.getAccountBalance(accountId), 0.001);
        DataBaseAssertions.assertAccountBalance(accountId, expectedBalance);
    }

    // проверка, что баланс не изменился через api и дб
    private void assertBalanceUnchanged(UserSteps steps, long accountId, double balanceBefore) {
        assertEquals(balanceBefore, steps.getAccountBalance(accountId), 0.001);
        DataBaseAssertions.assertAccountBalanceUnchanged(accountId, balanceBefore);
    }

    @Test
    @UserSession(value = 2)
    public void senderCanTransferMoneyToRecipientsAccountTest() {
        // генерация случайного трансфера без учета границ с округлением до копеек
        double amount = RandomData.randomNonBoundaryTransferAmountRounded();

        // получение UserSteps отправителя и получателя
        UserSteps senderSteps = SessionStorage.getSteps(1);
        UserSteps recipientSteps = SessionStorage.getSteps(2);

        // создание счета отправителя и пополнение с запасом
        CreateAccountResponse senderAccount = senderSteps.createAccount();
        senderSteps.fundAtLeast((int) senderAccount.getId(), amount + TRANSFER_BALANCE_RESERVE);

        // создание счета получателя через api
        CreateAccountResponse receiverAccount = recipientSteps.createAccount();

        // получение зарегистрированного имени получателя через api
        String recipientName = recipientSteps.getProfile().getName();
        assertThat(recipientName).isNotBlank();

        // получение балансов обоих счетов ДО трансфера через api и бд
        double senderBalanceBefore = senderSteps.getAccountBalance(senderAccount.getId());
        double recipientBalanceBefore = recipientSteps.getAccountBalance(receiverAccount.getId());

        DataBaseAssertions.assertAccountBalance(senderAccount.getId(), senderBalanceBefore);
        DataBaseAssertions.assertAccountBalance(receiverAccount.getId(), recipientBalanceBefore);

        // выполнение трансфера через ui
        new TransferPage().open()
                .checkPageIsOpened()
                .selectAccount(senderAccount.getId())
                .enterRecipientName(recipientName)
                .enterRecipientAccountNumber(String.valueOf(receiverAccount.getAccountNumber()))
                .enterAmount(amount)
                .confirmTransfer()
                .sendTransfer()
                .checkAlertMessageAndAccept(BankAlert.TRANSFER_SUCCESSFULLY.getMessage());

        // проверка баланса отправителя и получателя после трансфера через api и бд
        assertBalance(senderSteps, senderAccount.getId(), senderBalanceBefore - amount);
        assertBalance(recipientSteps, receiverAccount.getId(), recipientBalanceBefore + amount);
    }

    @Test
    @UserSession(value = 2)
    public void senderCanTransferMaxAmountToRecipientsAccountTest() {
        // макс разрешенный трансфер
        double amount = RandomData.MAX_TRANSFER;

        // получение UserSteps отправителя и получателя
        UserSteps senderSteps = SessionStorage.getSteps(1);
        UserSteps recipientSteps = SessionStorage.getSteps(2);

        // создание счета отправителя через api и пополнение
        CreateAccountResponse senderAccount = senderSteps.createAccount();
        senderSteps.fundAtLeast((int) senderAccount.getId(), amount + TRANSFER_BALANCE_RESERVE);

        // создание счета получателя через api
        CreateAccountResponse receiverAccount = recipientSteps.createAccount();

        // получение зарегистрированного имени получателя через api
        String recipientName = recipientSteps.getProfile().getName();
        assertThat(recipientName).isNotBlank();

        // получение баланса обоих счетов ДО трансфера через api и бд
        double senderBalanceBefore = senderSteps.getAccountBalance(senderAccount.getId());
        double recipientBalanceBefore = recipientSteps.getAccountBalance(receiverAccount.getId());

        DataBaseAssertions.assertAccountBalance(senderAccount.getId(), senderBalanceBefore);
        DataBaseAssertions.assertAccountBalance(receiverAccount.getId(), recipientBalanceBefore);

        // выполнение трансфера через ui
        new TransferPage().open()
                .checkPageIsOpened()
                .selectAccount(senderAccount.getId())
                .enterRecipientName(recipientName)
                .enterRecipientAccountNumber(String.valueOf(receiverAccount.getAccountNumber()))
                .enterAmount(amount)
                .confirmTransfer()
                .sendTransfer()
                .checkAlertMessageAndAccept(BankAlert.TRANSFER_SUCCESSFULLY.getMessage());

        // проверка баланса отправителя и получателя после трансфера через api и бд
        assertBalance(senderSteps, senderAccount.getId(), senderBalanceBefore - amount);
        assertBalance(recipientSteps, receiverAccount.getId(), recipientBalanceBefore + amount);
    }

    @Test
    @UserSession(value = 2)
    public void senderCannotTransferMoreThanValidAmountTest() {
        // невалидная сумма трансфера
        double amount = INVALID_TRANSFER_AMOUNT;

        // получение UserSteps отправителя и получателя
        UserSteps senderSteps = SessionStorage.getSteps(1);
        UserSteps recipientSteps = SessionStorage.getSteps(2);

        // создание счета отправителя и пополнение
        CreateAccountResponse senderAccount = senderSteps.createAccount();
        senderSteps.fundAtLeast((int) senderAccount.getId(), amount);

        // создание счета получателя через api
        CreateAccountResponse receiverAccount = recipientSteps.createAccount();

        // получение зарегистрированного имени получателя через api
        String recipientName = recipientSteps.getProfile().getName();
        assertThat(recipientName).isNotBlank();

        // получение баланса обоих счетов ДО трансфера через api и бд
        double senderBalanceBefore = senderSteps.getAccountBalance(senderAccount.getId());
        double recipientBalanceBefore = recipientSteps.getAccountBalance(receiverAccount.getId());

        DataBaseAssertions.assertAccountBalance(senderAccount.getId(), senderBalanceBefore);
        DataBaseAssertions.assertAccountBalance(receiverAccount.getId(), recipientBalanceBefore);

        // выполнение трансфера через ui
        new TransferPage().open()
                .checkPageIsOpened()
                .selectAccount(senderAccount.getId())
                .enterRecipientName(recipientName)
                .enterRecipientAccountNumber(String.valueOf(receiverAccount.getAccountNumber()))
                .enterAmount(amount)
                .confirmTransfer()
                .sendTransfer()
                .checkAlertMessageAndAccept(BankAlert.TRANSFER_AMOUNT_CANNOT_EXCEED_10000.getMessage());

        // проверка, что баланс отправителя и получателя не изменился через api и бд
        assertBalanceUnchanged(senderSteps, senderAccount.getId(), senderBalanceBefore);
        assertBalanceUnchanged(recipientSteps, receiverAccount.getId(), recipientBalanceBefore);
    }
}
