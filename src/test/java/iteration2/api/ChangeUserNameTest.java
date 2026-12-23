package iteration2.api;

import api.dao.UserDao;
import api.generators.RandomData;
import api.models.ChangeUserNameRequest;
import api.models.ChangeUserNameResponse;
import api.models.CreateUserRequest;
import api.models.Customer;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.skelethon.requesters.ValidatedCrudRequester;
import api.requests.steps.AdminSteps;
import api.requests.steps.DataBaseSteps;
import api.specs.RequestSpecs;
import api.specs.ResponseSpecs;
import common.annotations.APIVersion;
import iteration1.api.BaseTest;
import org.apache.http.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

// наследование от BaseTest, чтобы использовать мягкие проверки softly
@APIVersion("with_database")
public class ChangeUserNameTest extends BaseTest {
    private String username;
    private String password;

    @BeforeEach
    public void setUp() {
        CreateUserRequest user = AdminSteps.createUser();
        username = user.getUsername();
        password = user.getPassword();
    }

    // позитивный тест: проверка успешное изменение имени
    @Tag("bug")
    @Disabled("Backend bug: PUT returns the new name but does not persist it in the database.")
    @Test
    public void userCanChangeNameWithCorrectData() {
        // генерация имени
        String newName = RandomData.randomValidFullName();
        System.out.println("Name after create: " + DataBaseSteps.getUserByUsername(username).getName());

        // создание тела put-запроса с новым именем
        ChangeUserNameRequest request = ChangeUserNameRequest.builder()
                .name(newName)
                .build();

        // отправка запроса с авторизацией и проверкой статуса
        // ValidatedCrudRequester -> преобразование тело ответа в ChangeUserNameResponse
        ChangeUserNameResponse response =
                new ValidatedCrudRequester<ChangeUserNameResponse>(
                        RequestSpecs.authAsUser(username, password),
                        Endpoint.CHANGE_USER_NAME,
                        ResponseSpecs.requestReturnsOK()
                ).put(request);

        System.out.println("Name after put: " + DataBaseSteps.getUserByUsername(username).getName());

        System.out.println("CHANGE USER RESPONSE: " + response);

        // проверка, что в ответе присутствует инфо о юзере
        // жeсткая проверка остановит тест, если объект отсутствует
        assertThat(response).isNotNull();
        assertThat(response.getCustomer()).isNotNull();

        // проверка, что сервер вернул новое имя
        softly.assertThat(response.getCustomer().getName()).isEqualTo(request.getName());

        // проверка, что новое имя сохранилось в бд
        UserDao userDao = DataBaseSteps.getUserByUsername(username);
        softly.assertThat(userDao.getName())
                .as("Имя пользователя в БД после успешного изменения")
                .isEqualTo(newName);
    }

    // источник тестовых данных для негативных проверок
    public static Stream<Arguments> invalidNames() {
        return Stream.of(
                Arguments.of("Bob", HttpStatus.SC_BAD_REQUEST),
                Arguments.of("Bob Joy Bob", HttpStatus.SC_BAD_REQUEST),
                Arguments.of("Bob1 Joy", HttpStatus.SC_BAD_REQUEST),
                Arguments.of("Bob! Joy", HttpStatus.SC_BAD_REQUEST),
                Arguments.of("BobJoy", HttpStatus.SC_BAD_REQUEST),
                Arguments.of("", HttpStatus.SC_BAD_REQUEST)
        );
    }

    @ParameterizedTest
    @MethodSource("invalidNames")
    public void userCannotChangeNameWithInvalidData(String name, int expectedStatusCode) {
        // получение тек профиля пользователя до попытки изменения имени
        Customer profileBefore =
                new ValidatedCrudRequester<Customer>(
                        RequestSpecs.authAsUser(username, password),
                        Endpoint.CHANGE_USER_NAME,
                        ResponseSpecs.requestReturnsOK()
                ).get(Customer.class);
        System.out.println("PROFILE BEFORE: " + profileBefore);

        // проверка, что профиль получен и имя заполнено
        assertThat(profileBefore).isNotNull();
        assertThat(profileBefore.getName()).isNotBlank();

        // получение имени пользователя из бд до изменения
        UserDao userBefore = DataBaseSteps.getUserByUsername(username);
        String currentName = profileBefore.getName();

        softly.assertThat(userBefore.getName())
                .as("Имя пользователя в БД до изменения")
                .isEqualTo(currentName);

        // создание запрос с именем из набора тестовых данных
        ChangeUserNameRequest request = ChangeUserNameRequest.builder()
                .name(name)
                .build();

        // отправка put-запроса и проверка ожид результата
        new CrudRequester(
                RequestSpecs.authAsUser(username, password),
                Endpoint.CHANGE_USER_NAME,
                ResponseSpecs.requestReturnsStatusCode(expectedStatusCode)
        ).put(request);

        // получение профиля повторно после попытки изменения имени
        Customer profileAfter =
                new ValidatedCrudRequester<Customer>(
                        RequestSpecs.authAsUser(username, password),
                        Endpoint.CHANGE_USER_NAME,
                        ResponseSpecs.requestReturnsOK()
                ).get(Customer.class);

        // получение пользователя из бд после попытки изменения имени
        UserDao userAfter = DataBaseSteps.getUserByUsername(username);

        // проверка, что некорректный запрос не изменил имя пользователя в api и бд
        softly.assertThat(profileAfter.getName())
                .as("Имя пользователя не должно измениться через API")
                .isEqualTo(currentName);

        softly.assertThat(userAfter.getName())
                .as("Имя пользователя не должно измениться через БД")
                .isEqualTo(userBefore.getName());
    }
}