package api.database;

import api.dao.AccountDao;
import api.dao.UserDao;
import api.dao.comparison.DaoAndModelAssertions;
import api.models.CreateAccountResponse;
import api.models.CreateUserResponse;
import api.models.UserRole;
import api.requests.steps.DataBaseSteps;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

public class DataBaseAssertions {
    public static void assertUserMatches(CreateUserResponse user) {
        UserDao userDao = DataBaseSteps.getUserByUsername(user.getUsername());

        DaoAndModelAssertions.assertThat(user, userDao).match();
    }

    public static void assertAccountMatches(CreateAccountResponse account) {
        AccountDao accountDao = DataBaseSteps.getAccountByAccountNumber(account.getAccountNumber());

        DaoAndModelAssertions.assertThat(account, accountDao).match();
    }

    public static void assertUserExists(String username, UserRole role) {
        UserDao userDao = DataBaseSteps.getUserByUsername(username);

        assertThat(userDao).isNotNull();
        assertThat(userDao.getUsername()).isEqualTo(username);
        assertThat(userDao.getRole()).isEqualTo(role.name());
    }

    public static void assertUserDoesNotExist(String username) {
        UserDao user = DataBaseSteps.findUserByUsername(username);
        assertThat(user).isNull();
    }

    public static void assertAccountBalance(Long accountId, double expectedBalance) {
        AccountDao accountDao = DataBaseSteps.getAccountById(accountId);

        assertThat(accountDao).isNotNull();
        assertThat(accountDao.getBalance()).isCloseTo(expectedBalance, within(0.001));
    }

    public static void assertAccountBalanceUnchanged(Long accountId, double balanceBefore) {
        assertAccountBalance(accountId, balanceBefore);
    }
}
