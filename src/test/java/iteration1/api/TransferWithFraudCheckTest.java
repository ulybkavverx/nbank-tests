package iteration1.api;

import api.models.TransferResponse;
import api.models.comparison.ModelAssertions;
import common.annotations.FraudCheckMock;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith({FraudCheckWireMockExtension.class})
public class TransferWithFraudCheckTest extends BaseTest {
    // APPROVED
    @Test
    @FraudCheckMock(
            status = "SUCCESS",
            decision = "APPROVED",
            riskScore = 0.2,
            reason = "Low risk transaction",
            requiresManualReview = false,
            additionalVerificationRequired = false
    )
    public void shouldApproveTransferWhenFraudCheckApproves() {
        // подготовка
        FraudCheckTestData testData = FraudCheckTestData.create(); // создание отправителя, получателя

        TransferResponse transferResponse = testData.executeTransfer(); // выполнение трансфера

        TransferResponse expectedResponse = TransferResponse.builder() // ответ
                .status("APPROVED")
                .message("Transfer approved and processed immediately")
                .amount(testData.getTransferAmount())
                .senderAccountId(testData.getSenderAccount().getId())
                .receiverAccountId(testData.getReceiverAccount().getId())
                .fraudRiskScore(0.2)
                .fraudReason("Low risk transaction")
                .requiresManualReview(false)
                .requiresVerification(false)
                .build();

        ModelAssertions.assertThatModels(expectedResponse, transferResponse).match();
    }

    // BLOCKED
    @Test
    @FraudCheckMock(
            status = "SUCCESS",
            decision = "BLOCKED",
            riskScore = 0.9,
            reason = "High risk transaction"
    )
    public void shouldBlockTransferWhenFraudCheckBlocks() {
        FraudCheckTestData testData = FraudCheckTestData.create();

        TransferResponse transferResponse = testData.executeTransfer();

        TransferResponse expectedResponse = TransferResponse.builder()
                .status("BLOCKED")
                .message("Transfer blocked due to fraud detection")
                .amount(testData.getTransferAmount())
                .senderAccountId(testData.getSenderAccount().getId())
                .receiverAccountId(testData.getReceiverAccount().getId())
                .fraudRiskScore(0.9)
                .fraudReason("High risk transaction")
                .requiresManualReview(false)
                .requiresVerification(false)
                .build();

        ModelAssertions.assertThatModels(expectedResponse, transferResponse).match();
    }

    // REVIEW_REQUIRED по decision
    @Test
    @FraudCheckMock(
            status = "SUCCESS",
            decision = "REVIEW_REQUIRED",
            riskScore = 0.7,
            reason = "Suspicious transaction"
    )
    public void shouldRequireManualReviewWhenDecisionIsReviewRequired() {
        FraudCheckTestData testData = FraudCheckTestData.create();

        TransferResponse transferResponse = testData.executeTransfer();

        TransferResponse expectedResponse = TransferResponse.builder()
                .status("MANUAL_REVIEW_REQUIRED")
                .message("Transfer requires manual review")
                .amount(testData.getTransferAmount())
                .senderAccountId(testData.getSenderAccount().getId())
                .receiverAccountId(testData.getReceiverAccount().getId())
                .fraudRiskScore(0.7)
                .fraudReason("Suspicious transaction")
                .requiresManualReview(false)
                .requiresVerification(false)
                .build();

        ModelAssertions.assertThatModels(expectedResponse, transferResponse).match();
    }

    // REVIEW_REQUIRED по флагу
    @Test
    @FraudCheckMock(
            status = "SUCCESS",
            decision = "VERIFICATION_REQUIRED",
            riskScore = 0.6,
            reason = "Additional verification needed"
    )
    public void shouldRequireVerificationWhenDecisionIsVerificationRequired() {
        FraudCheckTestData testData = FraudCheckTestData.create();

        TransferResponse transferResponse = testData.executeTransfer();

        TransferResponse expectedResponse = TransferResponse.builder()
                .status("VERIFICATION_REQUIRED")
                .message("Additional verification required")
                .amount(testData.getTransferAmount())
                .senderAccountId(testData.getSenderAccount().getId())
                .receiverAccountId(testData.getReceiverAccount().getId())
                .fraudRiskScore(0.6)
                .fraudReason("Additional verification needed")
                .requiresManualReview(false)
                .requiresVerification(false)
                .build();

        ModelAssertions.assertThatModels(expectedResponse, transferResponse).match();
    }

    // VERIFICATION_REQUIRED по decision
    @Test
    @FraudCheckMock(
            status = "SUCCESS",
            decision = "APPROVED",
            riskScore = 0.7,
            reason = "Manual review flag",
            requiresManualReview = true
    )
    public void shouldRequireManualReviewWhenManualReviewFlagIsTrue() {
        FraudCheckTestData testData = FraudCheckTestData.create();

        TransferResponse transferResponse = testData.executeTransfer();

        TransferResponse expectedResponse = TransferResponse.builder()
                .status("MANUAL_REVIEW_REQUIRED")
                .message("Transfer requires manual review")
                .amount(testData.getTransferAmount())
                .senderAccountId(testData.getSenderAccount().getId())
                .receiverAccountId(testData.getReceiverAccount().getId())
                .fraudRiskScore(0.7)
                .fraudReason("Manual review flag")
                .requiresManualReview(true)
                .requiresVerification(false)
                .build();

        ModelAssertions.assertThatModels(expectedResponse, transferResponse).match();
    }

    // VERIFICATION_REQUIRED по флагу
    @Test
    @FraudCheckMock(
            status = "SUCCESS",
            decision = "APPROVED",
            riskScore = 0.6,
            reason = "Additional verification flag",
            additionalVerificationRequired = true
    )
    public void shouldRequireAdditionalVerificationWhenVerificationFlagIsTrue() {
        FraudCheckTestData testData = FraudCheckTestData.create();

        TransferResponse transferResponse = testData.executeTransfer();

        TransferResponse expectedResponse = TransferResponse.builder()
                .status("VERIFICATION_REQUIRED")
                .message("Additional verification required")
                .amount(testData.getTransferAmount())
                .senderAccountId(testData.getSenderAccount().getId())
                .receiverAccountId(testData.getReceiverAccount().getId())
                .fraudRiskScore(0.6)
                .fraudReason("Additional verification flag")
                .requiresManualReview(false)
                .requiresVerification(true)
                .build();

        ModelAssertions.assertThatModels(expectedResponse, transferResponse).match();
    }

    // httpStatus = 500
    @Test
    @FraudCheckMock(httpStatus = 500)
    public void shouldFallbackToManualReviewWhenFraudServiceReturnsServerError() {
        // подготовка отправителя
        FraudCheckTestData testData = FraudCheckTestData.create();

        TransferResponse transferResponse = testData.executeTransfer();

        TransferResponse expectedResponse = TransferResponse.builder()
                .status("MANUAL_REVIEW_REQUIRED")
                .message("Transfer requires manual review")
                .amount(testData.getTransferAmount())
                .transactionId(transferResponse.getTransactionId())
                .senderAccountId(testData.getSenderAccount().getId())
                .receiverAccountId(testData.getReceiverAccount().getId())
                .fraudRiskScore(0.5)
                .fraudReason(transferResponse.getFraudReason())
                .requiresManualReview(true)
                .requiresVerification(false)
                .build();

        ModelAssertions.assertThatModels(expectedResponse, transferResponse).match();
    }

    // connection error
    @Test
    @FraudCheckMock(connectionError = true)
    public void shouldFallbackToManualReviewWhenFraudServiceConnectionFails() {
        FraudCheckTestData testData = FraudCheckTestData.create();

        TransferResponse transferResponse = testData.executeTransfer();

        TransferResponse expectedResponse = TransferResponse.builder()
                .status("MANUAL_REVIEW_REQUIRED")
                .message("Transfer requires manual review")
                .amount(testData.getTransferAmount())
                .transactionId(transferResponse.getTransactionId())
                .senderAccountId(testData.getSenderAccount().getId())
                .receiverAccountId(testData.getReceiverAccount().getId())
                .fraudRiskScore(0.5)
                .fraudReason("Fraud detection service is currently unavailable")
                .requiresManualReview(true)
                .requiresVerification(false)
                .build();

        ModelAssertions.assertThatModels(expectedResponse, transferResponse).match();
    }
}
