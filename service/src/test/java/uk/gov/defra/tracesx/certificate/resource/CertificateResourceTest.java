package uk.gov.defra.tracesx.certificate.resource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import uk.gov.defra.tracesx.certificate.model.Certificate;
import uk.gov.defra.tracesx.certificate.service.CertificateService;
import uk.gov.defra.tracesx.certificate.utils.ReferenceNumberGenerator;

@ExtendWith(MockitoExtension.class)
class CertificateResourceTest {

  @Mock
  private CertificateService certificateService;

  @Test
  void shouldCreateCertificateWithSanitizedHtmlContent() throws Exception {
    var reference = new ReferenceNumberGenerator("CHEDD.GB.2018.1010007");
    var resource = new CertificateResource(certificateService);
    byte[] expectedBinaryData = {1, 2, 3};
    when(certificateService.getPdf(reference, "<html></html>"))
        .thenReturn(new Certificate(reference, expectedBinaryData));

    ResponseEntity<byte[]> response = resource.getCertificateFromContent(
        reference, "<html><script>alert('bad')</script></html>");

    assertThat(response.getBody()).isEqualTo(expectedBinaryData);
  }
}
