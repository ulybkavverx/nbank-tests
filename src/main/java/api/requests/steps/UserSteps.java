package api.requests.steps;

import api.models.Account;
import api.models.BaseModel;
import api.models.ChangeUserNameRequest;
import api.models.ChangeUserNameResponse;
import api.models.CreateAccountResponse;
import api.models.CreateUserResponse;
import api.models.DepositMoneyRequest;
import api.models.TransferMoneyRequest;
import api.models.TransferRequest;
import api.models.TransferResponse;
import api.requests.AccountRequester;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.skelethon.requesters.ValidatedCrudRequester;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import io.restassured.specification.RequestSpecification;
import org.apache.http.HttpStatus;

import java.util.Comparator;
import java.util.List;

public class UserSteps {
    private final RequestSpecification requestSpecification;

    public UserSteps(String username, String password) {
        this.requestSpecification =
                RequestSpecs.authAsUser(username, password); // мой вариант
    }

    // получение всех аккаунтов тек юзера
    public List<CreateAccountResponse> getAllAccounts() {
        return new ValidatedCrudRequester<CreateAccountResponse>(
                requestSpecification,
                Endpoint.CUSTOMER_ACCOUNTS,
                ResponseSpecs.requestReturnsOK()
        ).getAll(CreateAccountResponse[].class);
    }

    // список акков текущего юзера
    public List<Account> getAccounts() {
        return new AccountRequester(
                requestSpecification,
                ResponseSpecs.requestReturnsOK()
        ).getAccounts();
    }

    // отправка post-запроса с проверкой ожид статус-кода
    private void sendPostRequest(Endpoint endpoint, BaseModel request, int expectedStatusCode) {
        new CrudRequester(
                requestSpecification,
                endpoint,
                ResponseSpecs.requestReturnsStatusCode(expectedStatusCode)
        ).post(request);
    }

    // пополнение указанного акка на заданную сумму, проверка статуса
    public void depositMoney(long accountId, double amount, int expectedStatusCode) {
        DepositMoneyRequest request = DepositMoneyRequest.builder()
                .accountId(accountId)
                .amount(amount)
                .build();

        sendPostRequest(Endpoint.DEPOSIT_MONEY, request, expectedStatusCode);
    }

    // перевод между аккаунтами с проверкой статус-кода
    public void transferMoney(int senderAccountId, int receiverAccountId, double amount, int expectedStatusCode) {
        // сборка тела запроса с данными перевода
        TransferMoneyRequest request = TransferMoneyRequest.builder()
                .senderAccountId(senderAccountId)
                .receiverAccountId(receiverAccountId)
                .amount(amount)
                .build();

        // отправка запроса через общий requester и проверка статус-кода
        sendPostRequest(Endpoint.TRANSFER_MONEY, request, expectedStatusCode);
    }

    // создание нового счета для тек пользователя
    public CreateAccountResponse createAccount() {
        return new ValidatedCrudRequester<CreateAccountResponse>(
                requestSpecification,
                Endpoint.ACCOUNTS,
                ResponseSpecs.entityWasCreated()
        ).post(null);
    }

    // случайные допустим депозиты, пока баланс не станет >= target
    public void fundAtLeast(int accountId, double target) {
        long targetCents = Math.round(target * 100);
        while (Math.round(getAccountBalance(accountId) * 100) < targetCents) {
            double need = target - getAccountBalance(accountId);
            double deposit = Math.min(5000, Math.floor(need * 100) / 100.0);
            if (deposit < 0.01) {
                deposit = 0.01;
            }
            depositMoney(accountId, deposit, HttpStatus.SC_OK);
        }
    }

    // изменение имени тек юзера через api
    public ChangeUserNameResponse changeUserName(String name) {
        ChangeUserNameRequest request = ChangeUserNameRequest.builder()
                .name(name)
                .build();

        // отправка put запроса и получение ответа
        return new ValidatedCrudRequester<ChangeUserNameResponse>(
                requestSpecification,
                Endpoint.CHANGE_USER_NAME,
                ResponseSpecs.requestReturnsOK()
        ).put(request);
    }

    // получение профиля текущего юзера
    public CreateUserResponse getProfile() {
        return new ValidatedCrudRequester<CreateUserResponse>(
                requestSpecification,
                Endpoint.PROFILE,
                ResponseSpecs.requestReturnsOK()
        ).get();
    }

    // получение счета по индексу после сортировки по id, тк api может возвращать счета в разном порядке
    public Account getAccount(int accountIdx) {
        return getAccounts().stream()
                .sorted(Comparator.comparingInt(Account::getId))
                .toList()
                .get(accountIdx);
    }

    // получение конкретного счета юзера по его id
    public Account getAccountById(long accountId) {
        return getAccounts().stream()
                .filter(account -> account.getId() == accountId)
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "Счет с ID: " + accountId + " не найден"
                ));
    }

    // получение актуального баланса счета по id
    public double getAccountBalance(long accountId) {
        return getAccountById(accountId).getBalance();
    }

    public TransferResponse transferWithFraudCheck(
            long senderAccountId,
            long receiverAccountId,
            double amount
    ) {
        TransferRequest request = TransferRequest.builder()
                .senderAccountId(senderAccountId)
                .receiverAccountId(receiverAccountId)
                .amount(amount)
                .description("Test transfer with fraud check")
                .build();

        return new ValidatedCrudRequester<TransferResponse>(
                requestSpecification,
                Endpoint.TRANSFER_WITH_FRAUD_CHECK,
                ResponseSpecs.requestReturnsOK()
        ).post(request);
    }
}
