package iteration1.api;

import api.database.DataBaseAssertions;
import api.models.CreateAccountResponse;
import api.models.CreateUserRequest;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.skelethon.requesters.ValidatedCrudRequester;
import api.requests.steps.AdminSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import common.annotations.APIVersion;
import org.apache.hc.core5.http.HttpStatus;
import org.junit.jupiter.api.Test;

@APIVersion("with_database")
public class CreateAccountTest extends BaseTest {

    @Test
    public void userCanCreateAccountTest() {
        CreateUserRequest userRequest = AdminSteps.createUser();

        CreateAccountResponse createAccountResponse = new ValidatedCrudRequester<CreateAccountResponse>
                (RequestSpecs.authAsUser(userRequest.getUsername(), userRequest.getPassword()),
                        Endpoint.ACCOUNTS,
                        ResponseSpecs.entityWasCreated())
                .post(null);

        // проверка через бд: созданный счет существует
        DataBaseAssertions.assertAccountMatches(createAccountResponse);
    }

    // создание счета без авторизации
    @Test
    public void userCannotCreateAccountWithoutAuthorizationTest() {
        new CrudRequester(
                RequestSpecs.unauthSpec(),
                Endpoint.ACCOUNTS,
                ResponseSpecs.requestReturnsStatusCode(HttpStatus.SC_UNAUTHORIZED)
        ).post(null);
    }
}
