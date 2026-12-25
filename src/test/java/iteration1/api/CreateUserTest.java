package iteration1.api;

import api.dao.UserDao;
import api.database.DataBaseAssertions;
import api.generators.RandomModelGenerator;
import api.models.CreateUserRequest;
import api.models.CreateUserResponse;
import api.models.comparison.ModelAssertions;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.skelethon.requesters.ValidatedCrudRequester;
import api.requests.steps.AdminSteps;
import api.requests.steps.DataBaseSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import common.annotations.APIVersion;
import org.apache.hc.core5.http.HttpStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@APIVersion("with_database")
public class CreateUserTest extends BaseTest {
    @Test
    public void adminCanCreateUserWithCorrectData() {
        // подготовка данных
        CreateUserRequest createUserRequest =
                RandomModelGenerator.generate(CreateUserRequest.class);

        // post запрос
        CreateUserResponse createUserResponse = new ValidatedCrudRequester<CreateUserResponse>
                (RequestSpecs.adminSpec(),
                        Endpoint.ADMIN_USER,
                        ResponseSpecs.entityWasCreated())
                .post(createUserRequest);

        //get - получение списка юзеров
        List<CreateUserResponse> users = new ValidatedCrudRequester<CreateUserResponse>(
                RequestSpecs.adminSpec(),
                Endpoint.ADMIN_USER,
                ResponseSpecs.requestReturnsOK())
                .getAll(CreateUserResponse[].class);

        // get запрос для проверки созданного юзера
        CreateUserResponse userFromApi = users.stream()
                .filter(user -> user.getId() == createUserResponse.getId())
                .findFirst()
                .orElseThrow();

        // сравнение данных post и get
        ModelAssertions.assertThatModels(createUserRequest, userFromApi).match();

        // проверка через базу данных
        DataBaseAssertions.assertUserMatches(createUserResponse);
    }

    public static Stream<Arguments> userInvalidData() {
        return Stream.of(
                // username field validation
                Arguments.of("   ", "Password33$", "USER", "username", List.of("Username cannot be blank", "Username must contain only letters, digits, dashes, underscores, and dots")),
                Arguments.of("ab", "Password33$", "USER", "username", List.of("Username must be between 3 and 15 characters")),
                Arguments.of("abc$", "Password33$", "USER", "username", List.of("Username must contain only letters, digits, dashes, underscores, and dots")),
                Arguments.of("abc%", "Password33$", "USER", "username", List.of("Username must contain only letters, digits, dashes, underscores, and dots"))
        );

    }

    @MethodSource("userInvalidData")
    @ParameterizedTest
    public void adminCanNotCreateUserWithInvalidData(String username, String password, String role, String errorKey, List<String> errorValues) {
        CreateUserRequest createUserRequest = CreateUserRequest.builder()
                .username(username)
                .password(password)
                .role(role)
                .build();

        new CrudRequester(RequestSpecs.adminSpec(),
                Endpoint.ADMIN_USER,
                ResponseSpecs.requestReturnsBadRequest(errorKey, errorValues))
                .post(createUserRequest);

        // проверка, что юзер не появился в бд
        UserDao userDao = DataBaseSteps.findUserByUsername(username);
        assertThat(userDao).isNull();
    }

    // попытка создания юзера без прав администратора
    @Test
    public void userCannotCreateUserWithoutAdminRoleTest() {
        CreateUserRequest user = AdminSteps.createUser();

        CreateUserRequest request = RandomModelGenerator.generate(CreateUserRequest.class);

        // проверка отсутствия юзера в БД до запроса
        DataBaseAssertions.assertUserDoesNotExist(request.getUsername());

        // попытка создания юзера без прав администратора
        new CrudRequester(
                RequestSpecs.authAsUser(user.getUsername(), user.getPassword()),
                Endpoint.ADMIN_USER,
                ResponseSpecs.requestReturnsStatusCode(HttpStatus.SC_FORBIDDEN)
        ).post(request);

        // проверка, что юзер не появился в бд
        DataBaseAssertions.assertUserDoesNotExist(request.getUsername());
    }

    // попытка получения списка юзеров без прав администратора
    @Test
    public void userCannotGetAllUsersWithoutAdminRoleTest() {
        CreateUserRequest user = AdminSteps.createUser();

        // попытка получения списка пользователей без прав администратора
        new CrudRequester(
                RequestSpecs.authAsUser(user.getUsername(), user.getPassword()),
                Endpoint.ADMIN_USER,
                ResponseSpecs.requestReturnsStatusCode(HttpStatus.SC_FORBIDDEN)
        ).get();
    }

    // создание юзера без авторизации
    @Test
    public void userCannotCreateUserWithoutAuthorizationTest() {
        // генерация валидных данных нового юзера
        CreateUserRequest request = RandomModelGenerator.generate(CreateUserRequest.class);

        // проверка отсутствия юзера в бд до запроса
        DataBaseAssertions.assertUserDoesNotExist(request.getUsername());

        // отправка запроса без авторизации и ожидаем 401
        new CrudRequester(
                RequestSpecs.unauthSpec(),
                Endpoint.ADMIN_USER,
                ResponseSpecs.requestReturnsStatusCode(HttpStatus.SC_UNAUTHORIZED)
        ).post(request);

        // проверка, что юзер не был создан в бд
        DataBaseAssertions.assertUserDoesNotExist(request.getUsername());
    }

    // получение списка юзеров без авторизации
    @Test
    public void userCannotGetAllUsersWithoutAuthorizationTest() {
        // запрашиваем список юзеров без авторизации и ожидаем 401
        new CrudRequester(
                RequestSpecs.unauthSpec(),
                Endpoint.ADMIN_USER,
                ResponseSpecs.requestReturnsStatusCode(HttpStatus.SC_UNAUTHORIZED)
        ).get();
    }
}
