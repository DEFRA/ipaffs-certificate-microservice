# Certificate Microservice

## Introduction

Certificate service converts certificate HTML into a PDF attachment. Notification frontend
renders the HTML and handles the browser preview. The service packages all PDF assets locally.

### Dependencies

In order to run the service you will need the following dependencies

- JDK v25
- Maven v3

## Secret scanning
Secret scanning is setup using [truffleHog](https://github.com/trufflesecurity/truffleHog).
It is used as a pre-push hook and will scan any local commits being pushed

### Pre-push hook setup
1. Install [truffleHog](https://github.com/trufflesecurity/truffleHog)
    - 'brew install trufflesecurity/trufflehog/trufflehog'
2. Set DEFRA_WORKSPACE env var (`export DEFRA_WORKSPACE=/path/to/workspace`)
3. Run `mvn install` to configure hooks

## Set up
Ensure that you have the necessary configuration to resolve dependencies from Artifactory: https://eaflood.atlassian.net/wiki/spaces/IT/pages/1047823027/Artifactory

Copy `.env` file from `Defra Sharepoint` into the root of this project and run the service : 

From the service directory, run with:

```mvn spring-boot:run```

### Manual testing
Manually test endpoint

    http://localhost:6060/admin/health-check
    
And test endpoints with [appropriate security headers](https://eaflood.atlassian.net/wiki/spaces/IM/pages/1171489028/Generating+Security+Headers+for+Backend+Calls+in+Development)
    
    POST http://localhost:6060/certificate/{REFERENCE NUMBER}
    Content-Type: text/html

Use the certificate HTML as the request body. The caller needs `certificate.create`.
Older clients can still send the `url` query parameter. The service ignores it.

### Certificate print assets

The PDF renderer maps the certificate stylesheet, checkbox, logo and status image paths under
`/public/` to `service/src/main/resources/certificate-assets/`. It ignores cache-busting
queries such as `?v=1.0.0` and skips all other resources. The existing fonts are also bundled.

The print assets match
[Notification frontend at 86dd2db](https://github.com/DEFRA/ipaffs-frontend-notification/tree/86dd2db9ff6cc54ee5e7052a0b843324bb3bddd0/service/src/assets).
When the print design changes, update the PDF assets alongside the preview.

1. In the frontend's `service` directory, use the locked Sass version (currently 1.108.1)
   and the same compressed output as `build-assets.sh`. Expanded CSS can change PDF borders.
   Omit the browser source map.

   ```sh
   node_modules/.bin/sass --load-path=node_modules --no-source-map --style compressed \
     src/assets/sass/pages/_certificate.scss certificate.css
   ```

2. Copy the result to `certificate-assets/stylesheets/certificate.css`. Copy any changed
   `src/assets/images/icon-check.png`, `defra_logo.png` or `statuses/*.png` into the matching
   subdirectories of `certificate-assets/images/`. Update `CertificateAssets` and its tests
   if the frontend introduces a new asset path.
3. Run `mvn verify` in this repository's `service` directory. Compare blank and populated
   certificates against the previous output. If the design intentionally changes the styled
   PDF, review `target/payload-actual/styled.txt` before updating the corresponding fixture
   in `src/test/resources/integration/payload/`.

### Unit tests

From the service directory, run with:

    mvn test
    
The coverage report can be created with:

    mvn clean test jacoco:report
    
The coverage report can then be viewed by opening the `target/site/jacoco/index.html` file in your browser.

### Integration Tests

Integration tests (`*IT` classes) use Testcontainers, so Docker must be running. From the service directory, run unit and integration tests with:

    mvn verify

## How To Debug

Debug CertificateApplication with active profile set to `local`
  
### Properties
The following properties are used by the application (see required values in the .env file)

```
SERVICE_PORT
PROTOCOL
SECURITY_JWT_JWKS
SECURITY_JWT_ISS
SECURITY_JWT_AUD
ENV_DOMAIN
```

### Id (JWT) token validation environment

* `SECURITY_JWT_JWKS`: A comma-separated list of jwks urls (the urls where the authentication providers publish their public signing keys)
* `SECURITY_JWT_ISS`: A comma-separated list of issuers. The token must contain an `iss` claim that matches one of these values.
* `SECURITY_JWT_AUD`: A comma-separated list of audiences. The token must contain an `aud` claim that matches one of these values.

Each of these comma-separated values must have the same number of elements. 

### Logging into Azure for building Docker images

We've now moved to using the sandpit Docker ACR in Azure for our Docker base images. In order to build Docker images you'll now need to login to Azure and the ACR as follows.

You need to install the `az` cli tools. This can be done following the simple instructions here: https://docs.microsoft.com/en-us/cli/azure/install-azure-cli-macos?view=azure-cli-latest or indeed by just running
```
brew install azure-cli
```
Now login to Azure with the following command:
```
az login
```
This will prompt open a new tab in your browser and ask you to login. Login with your usual username and password for the VPN, the one ending in `@Defra.onmicrosoft.com`. After successfully logging in run the following command:
```
az acr login --name sndeuxfesacr001 --subscription AZR-SND
```
You should receive a message saying `Login Succeeded`. You should be able to build the Docker images as normal now.

You should only need to do this for the first time you pull the base image. In case of problems try removing `~/.azure` in your home directory and retry.

### Environment variables 
```
export SERVICE_PORT=6060
export PROTOCOL=https
export SECURITY_JWT_JWKS
export SECURITY_JWT_ISS
export SECURITY_JWT_AUD
export ENV_DOMAIN
   ```
