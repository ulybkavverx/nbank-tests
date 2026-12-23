package iteration2.ui;

import api.database.DataBaseAssertions;
import api.generators.RandomData;
import api.models.CreateUserResponse;
import api.requests.steps.UserSteps;
import common.annotations.APIVersion;
import common.annotations.UserSession;
import common.storage.SessionStorage;
import iteration1.ui.BaseUiTest;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import ui.pages.BankAlert;
import ui.pages.UserDashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

@Tag("bug")
@Disabled("Bug: changing the user's name through UI does not persist. API returns the old name.")
@APIVersion("with_database")
public class ChangeUserNameTest extends BaseUiTest {
    @Test
    @UserSession
    public void userCanSuccessfullyChangeNameTest() {
        // получение UserSteps тек юзера
        UserSteps userSteps = SessionStorage.getSteps();

        // получение тек профиля и проверка, что имя еще не задано в api и бд
        CreateUserResponse profileBefore = userSteps.getProfile();
        String oldName = profileBefore.getName();
        assertThat(oldName).isNotBlank();
        DataBaseAssertions.assertUserMatches(profileBefore);

        // генерация нового валидного имени юзера
        String newName = RandomData.randomValidFullName();

        // изменение имени через ui и проверка отображения нового имени на Dashboard
        new UserDashboard()
                .open()
                .checkWelcomeName(oldName)
                .openEditProfile()
                .enterName(newName)
                .saveChanges()
                .checkAlertMessageAndAccept(BankAlert.NAME_UPDATE_SUCCESSFULLY.getMessage())
                .goHome()
                .checkWelcomeName(newName);

        // получение обновленного профиля юзера через api, и проверка что новое имя сохранилось на сервере
        CreateUserResponse profileAfter = userSteps.getProfile();
        assertEquals(newName, profileAfter.getName());

        // проверка обновленных данных юзера через бд
        DataBaseAssertions.assertUserMatches(profileAfter);
    }

    @Test
    @UserSession
    public void userCannotChangeNameWithSingleWordTest() {
        // получение UserSteps тек юзера
        UserSteps userSteps = SessionStorage.getSteps();

        // получение тек профиля и проверка, что имя еще не задано в api и бд
        CreateUserResponse profileBefore = userSteps.getProfile();
        String oldName = profileBefore.getName();
        assertNotNull(oldName);
        DataBaseAssertions.assertUserMatches(profileBefore);

        // генерация нового НЕвалидного имени юзера с одним словом
        String newInvalidName = RandomData.randomSingleWordName();

        // попытка изменения имени через ui и проверка отображения имени на Dashboard
        new UserDashboard()
                .open()
                .checkWelcomeName(oldName)
                .openEditProfile()
                .enterName(newInvalidName)
                .saveChanges()
                .checkAlertMessageAndAccept(BankAlert.NAME_MUST_CONTAINS_2_WORDS_WITH_LETTERS_ONLY.getMessage())
                .goHome()
                .checkWelcomeName(UserDashboard.DEFAULT_USER_NAME);

        // получение обновленного профиля юзера через api, и проверка что имя НЕ изменилось на сервере
        CreateUserResponse profileAfter = userSteps.getProfile();
        assertEquals(oldName, profileAfter.getName());

        // проверка, что данные юзера в бд не изменились
        DataBaseAssertions.assertUserMatches(profileAfter);
    }

    @Test
    @UserSession
    public void userCannotChangeNameWithDigitTest() {
        // получение UserSteps тек юзера
        UserSteps userSteps = SessionStorage.getSteps();

        // получение тек профиля и проверка, что имя еще не задано в api и бд
        CreateUserResponse profileBefore = userSteps.getProfile();
        String oldName = profileBefore.getName();
        assertNotNull(oldName);
        DataBaseAssertions.assertUserMatches(profileBefore);

        // генерация нового НЕвалидного имени юзера с цифрой
        String newInvalidName = RandomData.randomFullNameWithDigit();

        // попытка изменения имени через ui и проверка отображения имени на Dashboard
        new UserDashboard()
                .open()
                .checkWelcomeName(oldName)
                .openEditProfile()
                .enterName(newInvalidName)
                .saveChanges()
                .checkAlertMessageAndAccept(BankAlert.NAME_MUST_CONTAINS_2_WORDS_WITH_LETTERS_ONLY.getMessage())
                .goHome()
                .checkWelcomeName(UserDashboard.DEFAULT_USER_NAME);

        // получение обновленного профиля юзера через api, проверка что имя НЕ изменилось на сервере
        CreateUserResponse profileAfter = userSteps.getProfile();
        assertEquals(oldName, profileAfter.getName());

        // проверка, что данные юзера в бд не изменились
        DataBaseAssertions.assertUserMatches(profileAfter);
    }
}
