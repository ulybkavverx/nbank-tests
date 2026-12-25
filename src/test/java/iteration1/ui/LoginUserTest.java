package iteration1.ui;

import api.database.DataBaseAssertions;
import api.models.CreateUserRequest;
import api.models.UserRole;
import api.requests.steps.AdminSteps;
import api.requests.steps.UserSteps;
import com.codeborne.selenide.Condition;
import common.annotations.APIVersion;
import common.annotations.Browsers;
import org.junit.jupiter.api.Test;
import ui.pages.AdminPanel;
import ui.pages.LoginPage;
import ui.pages.UserDashboard;

@APIVersion("with_database")
public class LoginUserTest extends BaseUiTest {
    @Test
    @Browsers({"chrome"})
    public void adminCanLoginWithCorrectDataTest() {
        CreateUserRequest admin = CreateUserRequest.getAdmin();

        new LoginPage().open().login(admin.getUsername(), admin.getPassword())
                .getPage(AdminPanel.class).getAdminPanelText().shouldBe(Condition.visible);

        // проверка через бд: админ существует
        DataBaseAssertions.assertUserExists(
                admin.getUsername(),
                UserRole.ADMIN
        );
    }

    @Test
    public void userCanLoginWithCorrectDataTest() {
        CreateUserRequest user = AdminSteps.createUser();

        UserSteps userSteps = new UserSteps(
                user.getUsername(),
                user.getPassword()
        );

        String name = userSteps.getProfile().getName();
        String expectedName = name == null || name.isBlank() ? "noname" : name;

        new LoginPage().open().login(user.getUsername(), user.getPassword())
                .getPage(UserDashboard.class).getWelcomeText()
                .shouldBe(Condition.visible)
                .shouldHave(Condition.exactText("Welcome, " + expectedName + "!"));

        // проверка через бд: юзер существует
        DataBaseAssertions.assertUserExists(
                user.getUsername(),
                UserRole.USER
        );
    }
}
