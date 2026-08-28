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


## MFA with X509 + Password

The server requires a client certificate at the TLS handshake. The certificate CN
must match an existing application username. The demo users are `admin`, `alice`,
and `bob`; generate and trust a new browser client certificate with PowerShell:

```powershell
.\scripts\new-client-certificate.ps1 -Username admin -ClientPassword "changeit123"
```

The command creates `certificates/client-admin-<timestamp>.p12` and imports its
public certificate into `src/main/resources/truststore.p12`. Restart the application
after running the command so embedded Tomcat reloads the truststore. For Microsoft
Edge, install the newest generated bundle into the Windows Current User personal
certificate store:

```powershell
.\scripts\install-client-certificate.ps1 -Username admin
```

The script securely prompts for the `ClientPassword`, replaces older certificates
for the same username, and installs the new private-key certificate where Edge can
use it. Restart Edge, select the new certificate when opening
`https://localhost:8443/`, and then sign in with that user's demo application
password: `password`. In Firefox, import the `.p12` under Settings > Privacy &
Security > Certificates > View Certificates > Your Certificates.

The generated `certificates/` directory is ignored by Git because its `.p12` files
contain private keys.
