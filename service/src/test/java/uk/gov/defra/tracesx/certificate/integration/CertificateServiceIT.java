package uk.gov.defra.tracesx.certificate.integration;

import static org.apache.http.HttpStatus.SC_OK;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import org.apache.http.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.EntityExchangeResult;

class CertificateServiceIT extends IntegrationBase {

  private final String REFERENCE = "CHEDA.GB.2018.1234567";
  private final String REFERENCE_INVALID = "CHEDA.INVALID.2018.1234567";

  @BeforeEach
  void setup() {
    givenUserHasPermissions(
        "certificate.create"
    );
  }

  @Test
  void shouldCreateCertificateFromHtml() {
    String htmlContent = "<p>hello world</p>";

    var response = getPdf(htmlContent, REFERENCE);

    assertThat(response.getStatus().value()).isEqualTo(SC_OK);
  }

  @Test
  void shouldForbidCertificateWithoutCreatePermission() {
    givenUserHasPermissions("notification.read");

    var response = getPdf("<p>hello world</p>", REFERENCE);

    assertThat(response.getStatus().value()).isEqualTo(HttpStatus.SC_FORBIDDEN);
  }

  @Test
  void shouldReturnBadRequestIfCountryCodeIsInvalid() {
    String htmlContent = "<p>hello world</p>";

    var response = getPdf(htmlContent, REFERENCE_INVALID);

    assertThat(response.getStatus().value()).isEqualTo(HttpStatus.SC_BAD_REQUEST);
  }

  @Test
  void shouldReturnBadRequestIfHtmlIsInvalid() {
    String htmlContent = "<p hello world";

    var response = getPdf(htmlContent, REFERENCE);

    assertThat(response.getStatus().value()).isEqualTo(HttpStatus.SC_BAD_REQUEST);
  }

  @Test
  void shouldCreateCertificateWithBundledAssetsWithoutUrl() throws IOException {
    var response = getPdf(certificateHtml(), REFERENCE);

    assertThat(response.getStatus().value()).isEqualTo(SC_OK);
  }

  private EntityExchangeResult<byte[]> getPdf(String htmlContent, String reference) {

    return webClient("AnaAdams")
        .post()
        .uri("/certificate/{reference}", reference)
        .bodyValue(htmlContent)
        .exchange()
        .expectBody()
        .returnResult();
  }

}
