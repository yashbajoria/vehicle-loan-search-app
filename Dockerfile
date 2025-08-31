FROM eclipse-temurin:17-jdk-alpine

WORKDIR /app

# Copy Maven wrapper and pom.xml
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

# Make mvnw executable (important for Linux containers)
RUN chmod +x ./mvnw

# Download dependencies
RUN ./mvnw dependency:go-offline -B

# Copy source code
COPY src ./src

# Build application
RUN ./mvnw clean package -DskipTests -B

# Find and copy the jar file (dynamic approach)
RUN find target -name "*.jar" -exec cp {} app.jar \;

# Expose port
EXPOSE 8080

# Run application
CMD ["java", "-jar", "app.jar"]
