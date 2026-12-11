package iteration1.api;

import api.generators.RandomData;
import api.models.CreateAccountResponse;
import api.models.CreateUserRequest;
import api.models.TransferResponse;
import api.requests.steps.AdminSteps;
import api.requests.steps.UserSteps;
import lombok.Getter;

import static wiremock.org.apache.hc.core5.http.HttpStatus.SC_OK;

/**
 * Подготовка тестовых данных для проверки переводов с Fraud Check
 */
public final class FraudCheckTestData {
    private final UserSteps senderSteps;
    @Getter
    private final CreateAccountResponse senderAccount;
    @Getter
    private final CreateAccountResponse receiverAccount;
    @Getter
    private final double transferAmount;

    private FraudCheckTestData(
            UserSteps senderSteps,
            CreateAccountResponse senderAccount,
            CreateAccountResponse receiverAccount,
            double transferAmount
    ) {
        this.senderSteps = senderSteps;
        this.senderAccount = senderAccount;
        this.receiverAccount = receiverAccount;
        this.transferAmount = transferAmount;
    }

    public static FraudCheckTestData create() {
        // создание отправителя
        CreateUserRequest sender = AdminSteps.createUser();
        UserSteps senderSteps = new UserSteps(sender.getUsername(), sender.getPassword());

        CreateAccountResponse senderAccount = senderSteps.createAccount();

        double depositAmount = RandomData.randomDepositAmount();
        senderSteps.depositMoney(senderAccount.getId(), depositAmount, SC_OK);

        // создание получателя
        CreateUserRequest receiver = AdminSteps.createUser();
        UserSteps receiverSteps = new UserSteps(receiver.getUsername(), receiver.getPassword());

        CreateAccountResponse receiverAccount = receiverSteps.createAccount();

        double transferAmount = RandomData.randomTransferAmountUpTo(depositAmount);

        return new FraudCheckTestData(
                senderSteps,
                senderAccount,
                receiverAccount,
                transferAmount
        );
    }

    // трансфер
    public TransferResponse executeTransfer() {
        return senderSteps.transferWithFraudCheck(
                senderAccount.getId(),
                receiverAccount.getId(),
                transferAmount
        );
    }
}
