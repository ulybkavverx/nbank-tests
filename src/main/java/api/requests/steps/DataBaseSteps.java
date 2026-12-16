package api.requests.steps;

import api.database.Condition;
import api.database.DBRequest;
import api.dao.UserDao;
import api.dao.AccountDao;
import api.configs.Config;
import common.helpers.StepLogger;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class DataBaseSteps {

    public enum Table {
        CUSTOMERS("customers"),
        ACCOUNTS("accounts");

        Table(String name) {
            this.name = name;
        }

        private final String name;

        public String getName() {
            return name;
        }
    }

    public static UserDao getUserByUsername(String username) {
        return StepLogger.log("Get user from database by username: " + username, () -> {
            UserDao user = DBRequest.builder()
                    .requestType(DBRequest.RequestType.SELECT)
                    .table(Table.CUSTOMERS.getName())
                    .where(Condition.equalTo("username", username))
                    .extractAs(UserDao.class);

            return requireUser(user, "User not found in database: " + username);
        });
    }

    public static UserDao getUserById(Long id) {
        return StepLogger.log("Get user from database by ID: " + id, () -> {
            UserDao user = DBRequest.builder()
                    .requestType(DBRequest.RequestType.SELECT)
                    .table(Table.CUSTOMERS.getName())
                    .where(Condition.equalTo("id", id))
                    .extractAs(UserDao.class);

            return requireUser(user, "User not found in database with ID: " + id);
        });
    }

    public static UserDao getUserByRole(String role) {
        return StepLogger.log("Get user from database by role: " + role, () -> {
            UserDao user = DBRequest.builder()
                    .requestType(DBRequest.RequestType.SELECT)
                    .table(Table.CUSTOMERS.getName())
                    .where(Condition.equalTo("role", role))
                    .extractAs(UserDao.class);

            return requireUser(user, "User not found in database with role: " + role);
        });
    }

    public static AccountDao getAccountByAccountNumber(String accountNumber) {
        return StepLogger.log("Get account from database by account number: " + accountNumber, () -> {
            AccountDao account = DBRequest.builder()
                    .requestType(DBRequest.RequestType.SELECT)
                    .table(Table.ACCOUNTS.getName())
                    .where(Condition.equalTo("account_number", accountNumber))
                    .extractAs(AccountDao.class);

            return requireAccount(account, "Account not found in database: " + accountNumber);
        });
    }

    public static AccountDao getAccountById(Long id) {
        return StepLogger.log("Get account from database by ID: " + id, () -> {
            AccountDao account = DBRequest.builder()
                    .requestType(DBRequest.RequestType.SELECT)
                    .table(Table.ACCOUNTS.getName())
                    .where(Condition.equalTo("id", id))
                    .extractAs(AccountDao.class);

            return requireAccount(account, "Account not found in database with ID: " + id);
        });
    }

    public static AccountDao getAccountByCustomerId(Long customerId) {
        return StepLogger.log("Get account from database by customer ID: " + customerId, () -> {
            AccountDao account = DBRequest.builder()
                    .requestType(DBRequest.RequestType.SELECT)
                    .table(Table.ACCOUNTS.getName())
                    .where(Condition.equalTo("customer_id", customerId))
                    .extractAs(AccountDao.class);

            return requireAccount(account, "Account not found in database for customer ID: " + customerId);
        });
    }

    public static void updateAccountBalance(Long accountId, Double newBalance) {
        StepLogger.log("Update account balance in database for account ID: " + accountId + " to: " + newBalance, () -> {
            try (Connection connection = DriverManager.getConnection(
                    Config.getProperty("db.url"),
                    Config.getProperty("db.username"),
                    Config.getProperty("db.password"))) {

                String sql = "UPDATE " + Table.ACCOUNTS.getName() + " SET balance = ? WHERE id = ?";
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setDouble(1, newBalance);
                    statement.setLong(2, accountId);
                    int rowsAffected = statement.executeUpdate();

                    if (rowsAffected == 0) {
                        throw new RuntimeException("No account found with ID: " + accountId);
                    }

                    return rowsAffected;
                }
            } catch (SQLException e) {
                throw new RuntimeException("Failed to update account balance", e);
            }
        });
    }

    // проверка, что юзер найден в бд
    private static UserDao requireUser(UserDao user, String message) {
        if (user == null) {
            throw new AssertionError(message);
        }
        return user;
    }

    // проверка, что счет найден в бд
    private static AccountDao requireAccount(AccountDao account, String message) {
        if (account == null) {
            throw new AssertionError(message);
        }
        return account;
    }

    // получение юзера по username, если он существует
    public static UserDao findUserByUsername(String username) {
        return StepLogger.log("Find user by username: " + username, () ->
                DBRequest.builder()
                        .requestType(DBRequest.RequestType.SELECT)
                        .table(Table.CUSTOMERS.getName())
                        .where(Condition.equalTo("username", username))
                        .extractAs(UserDao.class));
    }
}
