package iteration1.api;

import api.database.DataBaseAssertions;
import api.models.CreateUserRequest;
import api.models.CreateUserResponse;
import api.models.LoginUserRequest;
import api.models.UserRole;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.skelethon.requesters.ValidatedCrudRequester;
import api.requests.steps.AdminSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import common.annotations.APIVersion;
import org.apache.hc.core5.http.HttpStatus;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

@APIVersion("with_database")
public class LoginUserTest extends BaseTest {

    @Test
    public void adminCanGenerateAuthTokenTest() {
        LoginUserRequest userRequest = LoginUserRequest.builder()
                .username(RequestSpecs.ADMIN_USERNAME)
                .password(RequestSpecs.ADMIN_PASSWORD)
                .build();

        new ValidatedCrudRequester<CreateUserResponse>(RequestSpecs.unauthSpec(),
                Endpoint.LOGIN,
                ResponseSpecs.requestReturnsOK())
                .post(userRequest);

        // проверка через бд: админ существует
        DataBaseAssertions.assertUserExists(
                RequestSpecs.ADMIN_USERNAME,
                UserRole.ADMIN
        );
    }

    @Test
    public void userCanGenerateAuthTokenTest() {
        CreateUserRequest userRequest = AdminSteps.createUser();

        new CrudRequester(RequestSpecs.unauthSpec(),
                Endpoint.LOGIN,
                ResponseSpecs.requestReturnsOK())
                .post(LoginUserRequest.builder().username(userRequest.getUsername()).password(userRequest.getPassword()).build())
                .header(RequestSpecs.AUTHORIZATION_HEADER, Matchers.notNullValue());

        // проверка через бд: юзер существует
        DataBaseAssertions.assertUserExists(
                userRequest.getUsername(),
                UserRole.USER
        );
    }

    // авторизация с неверным паролем
    @Test
    public void userCannotGenerateAuthTokenWithInvalidPasswordTest() {
        // создание пользователя
        CreateUserRequest user = AdminSteps.createUser();

        // проверка существования пользователя в бд
        DataBaseAssertions.assertUserExists(
                user.getUsername(),
                UserRole.USER
        );

        // формирование запроса с неверным паролем
        LoginUserRequest request = LoginUserRequest.builder()
                .username(user.getUsername())
                .password(user.getPassword() + "1")
                .build();

        // попытка авторизации с неверным паролем и ожидаем 401
        new CrudRequester(
                RequestSpecs.unauthSpec(),
                Endpoint.LOGIN,
                ResponseSpecs.requestReturnsStatusCode(HttpStatus.SC_UNAUTHORIZED)
        ).post(request)
                .header(RequestSpecs.AUTHORIZATION_HEADER, Matchers.nullValue());
    }
}