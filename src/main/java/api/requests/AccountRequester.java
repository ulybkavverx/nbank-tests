package api.requests;

import api.configs.Config;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import api.models.Account;

import java.util.List;

import static io.restassured.RestAssured.given;

// Класс отвечает за получение аккаунтов пользователя
public class AccountRequester {
    private static final String API_VERSION = Config.getProperty("apiVersion");
    private final RequestSpecification requestSpecification;
    private final ResponseSpecification responseSpecification;

    public AccountRequester(RequestSpecification requestSpecification, ResponseSpecification responseSpecification) {
        this.requestSpecification = requestSpecification;
        this.responseSpecification = responseSpecification;
    }

    // получение списка аккаунтов текущего юзера
    public List<Account> getAccounts() {
        return given()
                .spec(requestSpecification)
                .get(API_VERSION + "/customer/accounts")
                .then()
                .assertThat()
                .spec(responseSpecification)
                .extract()
                .jsonPath()
                .getList("", Account.class);
    }
}
