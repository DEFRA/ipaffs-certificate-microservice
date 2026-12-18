package uk.gov.defra.tracesx.certificate.utils;

import com.openhtmltopdf.extend.FSStream;
import com.openhtmltopdf.extend.FSStreamFactory;
import com.openhtmltopdf.extend.FSUriResolver;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/** Resolves certificate HTML and CSS references exclusively against packaged print assets. */
final class CertificateAssets implements FSUriResolver, FSStreamFactory {

  static final String PROTOCOL = "asset";
  private static final String PREFIX = PROTOCOL + ":";
  private static final Pattern PUBLIC_ASSET = Pattern.compile(
      "/public/(stylesheets/certificate\\.css"
          + "|images/(icon-check|defra_logo|statuses/[a-z_]+)\\.png)");

  @Override
  public String resolveURI(String baseUri, String uri) {
    if (uri == null) {
      return null;
    }
    // OpenHTMLtoPDF can resolve a resource twice. Ignore the frontend's cache-busting query.
    String path = uri.startsWith(PREFIX) ? uri.substring(PREFIX.length()) : uri;
    int query = path.indexOf('?');
    if (query >= 0) {
      path = path.substring(0, query);
    }
    if (!PUBLIC_ASSET.matcher(path).matches()
        || CertificateAssets.class.getResource(resourceName(path)) == null) {
      return null;
    }
    return PREFIX + path;
  }

  @Override
  public FSStream getUrl(String uri) {
    String resolved = resolveURI(null, uri);
    if (resolved == null) {
      throw new IllegalArgumentException("Unknown certificate asset");
    }
    return new Asset(resourceName(resolved.substring(PREFIX.length())));
  }

  private static String resourceName(String path) {
    return "/certificate-assets" + path.substring("/public".length());
  }

  private record Asset(String name) implements FSStream {

    @Override
    public InputStream getStream() {
      return CertificateAssets.class.getResourceAsStream(name);
    }

    @Override
    public Reader getReader() {
      return new InputStreamReader(getStream(), StandardCharsets.UTF_8);
    }
  }
}
