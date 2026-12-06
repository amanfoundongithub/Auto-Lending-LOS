# Running the backend services

Install Java 25 and make sure `JAVA_HOME` points to it (or `java` on `PATH`
uses Java 25). Start the services from the repository root with:

```sh
bash run-services.sh
```

The script builds and starts each app containing a Spring Boot entry point,
and skips unfinished app scaffolds. Service logs share the terminal; press
Ctrl+C to stop all services. If one exits, the script stops the others.
The application, decision, and document services use RabbitMQ on
`localhost:5672`; configure MongoDB for the application service as needed.