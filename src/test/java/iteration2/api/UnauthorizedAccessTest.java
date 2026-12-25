package iteration2.api;

import api.requests.skelethon.Endpoint;
import api.requests.skelethon.requesters.CrudRequester;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import common.annotations.APIVersion;
import iteration1.api.BaseTest;
import org.apache.http.HttpStatus;
import org.junit.jupiter.api.Test;

@APIVersion("with_database")
public class UnauthorizedAccessTest extends BaseTest {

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
}
