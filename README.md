# SPRING-Security-7-WEB MVC

this code is based on the example found on the book "Learning Spring Boot 3.0" by Packt Publishing


To run the application, first make sure node, npm and the packages listed in the package.json files are installed by runing:

> mvn generate-resources

The install the application:

> mvn install

Then run the Application java class called "RestReactDemoApplication".

If you have the docker demon running on Ubuntu and can't run the containerized tests and you are on Ubuntu:

> sudo groupadd docker

> sudo gpasswd -a $USER docker

> sudo service docker restart

> sudo chmod 666 /var/run/docker.soc



-------------------
Workflow



/register → generate secret
↓
/qr → scan QR
↓
/login → PASSWORD → FACTOR_PASSWORD
↓
Spring redirects → /login/ott
↓
Enter OTP → FACTOR_OTT
↓
ACCESS GRANTED ✅


## Example certificate generation for localhost

.\keytool.exe -genkeypair -alias server -keyalg RSA -keystore server.p12 -storetype PKCS12   -storepass password -keypass password -dname "CN=localhost"

.\keytool.exe -genkeypair -alias client   -keystore client.p12 -storetype PKCS12 -storepass password -dname "CN=admin" -keyalg RSA

.\keytool.exe -export -alias client   -keystore client.p12 -file client.crt  -storepass password

.\keytool.exe -import -alias client   -file client.crt  -keystore truststore.p12 -storepass password -storetype PKCS12


## MFA with X509 + Password

`client-auth=need` is left as-is per the earlier choice (the client certificate is
required at the TLS handshake for every request). To test:

1. Import `client.p12` (CN=admin) into the browser.
2. Hit https://localhost:8443
3. Log in as `admin` / `pass`.
