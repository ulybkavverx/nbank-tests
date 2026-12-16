package iteration1.api;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import common.annotations.FraudCheckMock;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.util.Locale;

import static com.github.tomakehurst.wiremock.client.WireMock.*;

public class FraudCheckWireMockExtension implements BeforeEachCallback, AfterEachCallback {
    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(FraudCheckWireMockExtension.class);

    private static final String SERVER_KEY = "wireMockServer";
    private static final String CONTENT_TYPE_HEADER = "Content-Type";
    private static final String JSON_CONTENT_TYPE = "application/json";

    @Override
    public void beforeEach(ExtensionContext context) {
        // Find the FraudCheckMock annotation on the test method or class
        FraudCheckMock mockConfig = context.getTestMethod()
                .map(method -> method.getAnnotation(FraudCheckMock.class))
                .orElseGet(() -> context.getTestClass()
                        .map(clazz -> clazz.getAnnotation(FraudCheckMock.class))
                        .orElse(null));

        if (mockConfig != null) {
            setupWireMock(context, mockConfig);
        }
    }

    private void setupWireMock(ExtensionContext context, FraudCheckMock config) {
        // WireMock слушает все сетевые интерфейсы,
        // чтобы backend внутри Docker мог обращаться к нему через host.docker.internal
        WireMockServer wireMockServer = new WireMockServer(
                WireMockConfiguration.wireMockConfig().bindAddress("0.0.0.0").port(config.port())
        );

        wireMockServer.start();

        // Create the response body based on annotation parameters
        try {
            String responseBody = String.format(Locale.US, """
                            {
                            "status": "%s",
                            "decision": "%s",
                            "riskScore": %.1f,
                            "reason": "%s",
                            "requiresManualReview": %s,
                            "additionalVerificationRequired": %s
                            }
                            """,
                    config.status(),
                    config.decision(),
                    config.riskScore(),
                    config.reason(),
                    config.requiresManualReview(),
                    config.additionalVerificationRequired()
            );

            var response = aResponse()
                    .withStatus(config.httpStatus())
                    .withHeader(CONTENT_TYPE_HEADER, JSON_CONTENT_TYPE)
                    .withBody(responseBody);

            if (config.connectionError()) {
                response.withFault(
                        com.github.tomakehurst.wiremock.http.Fault.CONNECTION_RESET_BY_PEER);
            } else if (config.delayMs() > 0) {
                response.withFixedDelay(config.delayMs());
            }

            // Mock the fraud detection service endpoint
            wireMockServer.stubFor(post(urlPathMatching(config.endpoint()))
                    .willReturn(response));

            context.getStore(NAMESPACE).put(SERVER_KEY, wireMockServer);

        } catch (Exception e) {
            wireMockServer.stop();
            throw e;
        }
    }

    @Override
    public void afterEach(ExtensionContext context) {
        WireMockServer wireMockServer =
                context.getStore(NAMESPACE).remove(SERVER_KEY, WireMockServer.class);

        if (wireMockServer != null) {
            wireMockServer.stop();
        }
    }
}
