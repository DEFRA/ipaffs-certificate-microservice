package uk.gov.defra.tracesx.certificate.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockserver.model.HttpRequest.request;
import static org.mockserver.verify.VerificationTimes.never;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.EntityExchangeResult;

/**
 * Pins every response the service sends, so that a framework or library upgrade can't change
 * them unnoticed: a plain certificate, a styled one using the bundled stylesheet and watermark,
 * and the requests the service rejects. The status, content type,
 * Content-Disposition and body are compared with {@code integration/payload/<name>.txt}.
 *
 * <p>PDFs are compared byte for byte (as ISO-8859-1, so every byte round-trips) after masking
 * what changes on every run: the creation and modification dates and the document ID. Error
 * bodies written by Spring Boot have their timestamp checked for format and then masked.
 *
 * <p>On a mismatch the actual response is written to {@code target/payload-actual}.
 */
class PayloadContractIT extends IntegrationBase {

  private static final String PAYLOAD_DIR = "integration/payload/";
  private static final String REFERENCE = "CHEDA.GB.2018.1234567";
  private static final Pattern PDF_DATE = Pattern.compile(
      "/(CreationDate|ModDate) ?\\(D:\\d{14}[^)]*\\)");
  private static final Pattern PDF_ID = Pattern.compile(
      "/ID ?\\[ ?<[0-9A-Fa-f]+> ?<[0-9A-Fa-f]+> ?\\]");
  private static final Pattern XMP_DATE = Pattern.compile(
      "<(xmp:\\w+Date)>[^<]+</(xmp:\\w+Date)>");
  private static final Pattern ERROR_TIMESTAMP = Pattern.compile(
      "\"timestamp\":\"\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{3}\\+00:00\"");

  @BeforeEach
  void setUp() {
    givenUserHasPermissions("certificate.create");
  }

  @Test
  void plainCertificateWithoutUrl() {
    send("plain", REFERENCE, "<p>hello world</p>");
  }

  @Test
  void plainCertificateWithEmptyUrl() {
    send("plain", REFERENCE, "<p>hello world</p>", "?url=");
  }

  @Test
  void styledCertificateWithoutUrl() throws IOException {
    send("styled", REFERENCE, certificateHtml());
  }

  @Test
  void styledCertificateIgnoresLegacyUrl() throws IOException {
    send("styled", REFERENCE, certificateHtml(), "?url=" + MOCK_SERVER_CONTAINER.getEndpoint());

    usingStub().verify(request().withPath("/public/.*"), never());
  }

  @Test
  void draftReference() {
    send("draft_reference", "DRAFT.GB.2026.1234567", "<p>draft</p>");
  }

  @Test
  void invalidReference() {
    send("invalid_reference", "CHEDA.INVALID.2018.1234567", "<p>hello world</p>");
  }

  @Test
  void invalidHtml() {
    send("invalid_html", REFERENCE, "<p hello world");
  }

  @Test
  void resourceOnAnotherHost() {
    String html = "<html><head><link href=\"" + MOCK_SERVER_CONTAINER.getEndpoint()
        + "/style.css\" rel=\"stylesheet\" /></head><body><p>hello</p></body></html>";
    send("resource_on_another_host", REFERENCE, html);

    usingStub().verify(request().withPath("/style.css"), never());
  }

  private void send(String name, String reference, String html) {
    send(name, reference, html, "");
  }

  private void send(String name, String reference, String html, String query) {
    EntityExchangeResult<byte[]> result = webClient("AnaAdams").post()
        .uri("/certificate/" + reference + query)
        .contentType(MediaType.TEXT_HTML)
        .bodyValue(html)
        .exchange().expectBody().returnResult();
    assertPayload(name + ".txt", describe(result));
  }

  private static String describe(EntityExchangeResult<byte[]> result) {
    HttpHeaders headers = result.getResponseHeaders();
    byte[] content = result.getResponseBodyContent();
    String body = content == null ? "" : new String(content, StandardCharsets.ISO_8859_1);
    if (body.startsWith("%PDF")) {
      body = mask(PDF_DATE, body, "/$1 (<date>)");
      body = mask(PDF_ID, body, "/ID [<id>]");
      body = XMP_DATE.matcher(body).replaceAll("<$1><date></$2>");
    } else if (body.contains("\"timestamp\"")) {
      body = mask(ERROR_TIMESTAMP, body, "\"timestamp\":\"<timestamp>\"");
    }
    return "%d%nContent-Type: %s%nContent-Disposition: %s%n%n%s".formatted(
        result.getStatus().value(),
        headers.getContentType(),
        headers.getFirst(HttpHeaders.CONTENT_DISPOSITION),
        body);
  }

  private static String mask(Pattern pattern, String body, String replacement) {
    assertThat(body).containsPattern(pattern);
    return pattern.matcher(body).replaceAll(replacement);
  }

  private static void assertPayload(String expectedFile, String actual) {
    String expected = null;
    try (InputStream in = PayloadContractIT.class.getClassLoader()
        .getResourceAsStream(PAYLOAD_DIR + expectedFile)) {
      if (in != null) {
        expected = new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
      }
    } catch (IOException exception) {
      throw new IllegalStateException("Failed to read " + expectedFile, exception);
    }
    if (!actual.equals(expected)) {
      writeActual(expectedFile, actual);
    }
    assertThat(actual).as(expectedFile).isEqualTo(expected);
  }

  private static void writeActual(String name, String actual) {
    try {
      Path dir = Path.of("target", "payload-actual");
      Files.createDirectories(dir);
      Files.writeString(dir.resolve(name), actual, StandardCharsets.ISO_8859_1);
    } catch (IOException exception) {
      throw new IllegalStateException("Failed to write the actual " + name, exception);
    }
  }
}
