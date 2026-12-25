package api.assertions;

import api.database.DataBaseAssertions;
import api.models.Account;
import api.requests.steps.UserSteps;
import org.assertj.core.api.SoftAssertions;

import static org.assertj.core.api.Assertions.within;

public class AccountAssertions {
    private static final double BALANCE_TOLERANCE = 0.001;
    private final SoftAssertions softly;

    public AccountAssertions(SoftAssertions softly) {
        this.softly = softly;
    }

    // проверка ожидаемого баланса счета через api и бд
    public void assertAccountBalance(UserSteps userSteps, long accountId, double expectedBalance) {
        double actualBalance = userSteps.getAccountBalance(accountId);

        // проверка через API
        softly.assertThat(actualBalance)
                .as("API balance of account %s", accountId)
                .isCloseTo(expectedBalance, within(BALANCE_TOLERANCE));

        // проверка через БД
        DataBaseAssertions.assertAccountBalance(accountId, expectedBalance);
    }

    // проверка неизменности баланса одного счета
    public void assertBalanceUnchanged(UserSteps userSteps, Account accountBefore) {
        assertAccountBalance(
                userSteps,
                accountBefore.getId(),
                accountBefore.getBalance()
        );
    }

    // проверка неизменности балансов обоих счетов
    // после отклоненного перевода
    public void assertBalancesUnchanged(
            UserSteps senderUser,
            Account senderBefore,
            UserSteps receiverUser,
            Account receiverBefore
    ) {
        assertBalanceUnchanged(senderUser, senderBefore);
        assertBalanceUnchanged(receiverUser, receiverBefore);
    }

    // проверка балансов обоих счетов
    // после успешного перевода
    public void assertSuccessfulTransferBalances(
            UserSteps senderUser,
            Account senderBefore,
            UserSteps receiverUser,
            Account receiverBefore,
            double amount
    ) {
        // проверка списания у отправителя
        assertAccountBalance(
                senderUser,
                senderBefore.getId(),
                senderBefore.getBalance() - amount
        );

        // проверка зачисления у получателя
        assertAccountBalance(
                receiverUser,
                receiverBefore.getId(),
                receiverBefore.getBalance() + amount
        );
    }
}
