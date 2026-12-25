package api.generators;

import org.apache.commons.lang3.RandomStringUtils;

import java.util.concurrent.ThreadLocalRandom;

public class RandomData {
    private RandomData() {
    }

    public static final double MIN_MONEY = 0.01;
    public static final double MAX_DEPOSIT = 5_000.00;
    public static final double MAX_TRANSFER = 10_000.00;

    // случайный депозит
    public static double randomDepositUpTo(double maxInclusive) {
        double upper = Math.min(MAX_DEPOSIT, maxInclusive);
        int upperCents = (int) Math.floor(upper * 100);
        if (upperCents < 1) {
            return MIN_MONEY;
        }
        int cents = ThreadLocalRandom.current().nextInt(1, upperCents + 1);
        return cents / 100.0;
    }

    public static String getUserName() {
        return RandomStringUtils.insecure().nextAlphabetic(10);
    }

    public static String getPassword() {
        return RandomStringUtils.insecure().nextAlphabetic(3).toUpperCase() +
                RandomStringUtils.insecure().nextAlphabetic(5).toLowerCase() +
                RandomStringUtils.insecure().nextNumeric(3) + "$";
    }

    // генерация суммы от 0.01 до 5000.00
    public static double randomDepositAmount() {
        int amountInCents = ThreadLocalRandom.current().nextInt(1, 500001);
        return amountInCents / 100.0;
    }

    // генерация суммы, исключая граничные значения
    // диапазон: от 0.02 до 4999.99 включительно
    public static double randomNonBoundaryDepositAmount() {
        int amountCents = ThreadLocalRandom.current().nextInt(2, 500000);
        return amountCents / 100.0;
    }

    public static double randomNonBoundaryDepositAmountRounded() {
        return Math.round(randomNonBoundaryDepositAmount() * 100) / 100.0;
    }

    // генерация id для проверки несуществующего акка
    public static int getNonExistingAccountID() {
        return ThreadLocalRandom.current().nextInt(1_000_000, Integer.MAX_VALUE);
    }

    // генерация валидного имени
    public static String randomValidFullName() {
        String firstName = RandomStringUtils.insecure().nextAlphabetic(5);
        String lastName = RandomStringUtils.insecure().nextAlphabetic(7);

        return capitalize(firstName) + " " + capitalize(lastName);
    }

    // генерация невалидного имени, состоящего из одного слова
    public static String randomSingleWordName() {
        String name = RandomStringUtils.insecure().nextAlphabetic(5);
        return capitalize(name);
    }

    private static String capitalize(String value) {
        return value.substring(0, 1).toUpperCase() + value.substring(1).toLowerCase();
    }

    // генерация полного невалидного имени с цифрой в случайном слове
    public static String randomFullNameWithDigit() {
        String firstName = RandomStringUtils.insecure().nextAlphabetic(5);
        String lastName = RandomStringUtils.insecure().nextAlphabetic(6);

        int digit = ThreadLocalRandom.current().nextInt(0, 10);

        if (ThreadLocalRandom.current().nextBoolean()) {
            firstName += digit;
        } else {
            lastName += digit;
        }

        return capitalize(firstName) + " " + capitalize(lastName);
    }

    // генерация обычной суммы перевода без граничных значений
    // диапазон: от 0.02 до 9999.98 включительно
    public static double randomNonBoundaryTransferAmount() {
        double amountCents = ThreadLocalRandom.current().nextInt(2, 999_999);
        return amountCents / 100.0;
    }

    public static double randomNonBoundaryTransferAmountRounded() {
        return Math.round(randomNonBoundaryTransferAmount() * 100) / 100.0;
    }

    // генерация суммы перевода меньше доступного баланса
    public static double randomTransferAmountUpTo(double maxInclusive) {
        int maxCents = (int) Math.floor(maxInclusive * 100);

        if (maxCents <= 1) {
            throw new IllegalArgumentException("Available balance must be greater than 0.01");
        }

        int amountCents = ThreadLocalRandom.current().nextInt(1, maxCents);
        return amountCents / 100.0;
    }
}
